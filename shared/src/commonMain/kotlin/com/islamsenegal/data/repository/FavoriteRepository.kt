package com.islamsenegal.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.webAddress
import com.islamsenegal.db.FavoritePlaylist
import com.islamsenegal.db.FavoriteTrack
import com.islamsenegal.db.IslamSenegalDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FavoriteRepository(
    private val database: IslamSenegalDatabase,
) {
    private val queries get() = database.islamSenegalQueries

    fun getAllFavorites(): Flow<List<FavoriteTrack>> = queries.selectAll().asFlow().mapToList(Dispatchers.IO)

    fun getAllFavoriteIds(): Flow<Set<Int>> =
        queries
            .selectAllIds()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { list -> list.map { it.toInt() }.toSet() }

    fun isFavorite(id: Int): Flow<Boolean> =
        queries
            .isFavorite(id.toLong())
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { it ?: false }

    fun addFavorite(track: AudioTrack) {
        queries.insert(
            id = track.id?.toLong() ?: return,
            title = track.title,
            description = track.description,
            imageUrl = track.imageUrl,
            audioUrl = track.audioUrl,
            sdAudioUrl = track.sdAudioUrl,
            duration = track.duration?.toLong(),
            authorName = track.authorDisplayName,
            authorPhoto = track.author?.photo,
            categoryName = track.category?.name,
            createdAt = track.createdAt,
        )
    }

    fun removeFavorite(id: Int) {
        queries.deleteById(id.toLong())
    }

    fun toggleFavorite(track: AudioTrack) {
        val id = track.id?.toLong() ?: return
        val isFav = queries.isFavorite(id).executeAsOne()
        if (isFav) {
            queries.deleteById(id)
        } else {
            addFavorite(track)
        }
    }

    /** A cover address saved by an earlier version is checked like one from the API. */
    fun getFavoritePlaylists(): Flow<List<FavoritePlaylist>> =
        queries.selectFavoritePlaylists().asFlow().mapToList(Dispatchers.IO).map { rows ->
            rows.map { it.copy(coverUrl = webAddress(it.coverUrl)) }
        }

    fun isFavoritePlaylist(id: Int): Flow<Boolean> =
        queries
            .isFavoritePlaylist(id.toLong())
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { it ?: false }

    fun removeFavoritePlaylist(id: Int) {
        queries.deleteFavoritePlaylist(id.toLong())
    }

    fun toggleFavoritePlaylist(
        id: Int,
        title: String,
        coverUrl: String?,
    ) {
        queries.transaction {
            if (queries.isFavoritePlaylist(id.toLong()).executeAsOne()) {
                queries.deleteFavoritePlaylist(id.toLong())
            } else {
                queries.insertFavoritePlaylist(id.toLong(), title, coverUrl)
            }
        }
    }

    fun clearAll() {
        queries.deleteAll()
    }
}

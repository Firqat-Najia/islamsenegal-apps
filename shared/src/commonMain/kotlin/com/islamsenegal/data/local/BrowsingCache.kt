package com.islamsenegal.data.local

import co.touchlab.kermit.Logger
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.PlayablePlaylist
import com.islamsenegal.data.models.PlaylistSummary
import com.islamsenegal.db.IslamSenegalDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BrowsingCache(
    private val database: IslamSenegalDatabase,
) {
    private val queries get() = database.islamSenegalQueries
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun latestTracks(): List<AudioTrack> = read<List<AudioTrack>>("latest").orEmpty()

    suspend fun promotions(): List<PlaylistSummary> = read<List<PlaylistSummary>>("promotions").orEmpty()

    suspend fun playlist(id: Int): PlayablePlaylist? = read("playlist/$id")

    suspend fun saveLatestTracks(tracks: List<AudioTrack>) = save("latest", tracks)

    suspend fun savePromotions(playlists: List<PlaylistSummary>) = save("promotions", playlists)

    suspend fun savePlaylist(
        id: Int,
        playlist: PlayablePlaylist,
    ) {
        access {
            database.transaction {
                queries.saveContent("playlist/$id", json.encodeToString(playlist))
                queries.trimPlaylists()
            }
        }
    }

    private suspend inline fun <reified T> read(screen: String): T? =
        access { queries.cachedContent(screen).executeAsOneOrNull()?.let { json.decodeFromString<T>(it) } }

    private suspend inline fun <reified T> save(
        screen: String,
        content: T,
    ) {
        access { queries.saveContent(screen, json.encodeToString(content)) }
    }

    // A corrupt entry or a full disk must never prevent an online load.
    private suspend fun <T> access(block: () -> T): T? =
        withContext(Dispatchers.IO) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w(e) { "Unable to access browsing cache" }
                null
            }
        }
}

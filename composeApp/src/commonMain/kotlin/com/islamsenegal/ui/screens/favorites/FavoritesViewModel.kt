package com.islamsenegal.ui.screens.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Author
import com.islamsenegal.data.models.Category
import com.islamsenegal.data.models.WrittenFatwaSummary
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.data.repository.WrittenFatwaFavoriteRepository
import com.islamsenegal.db.FavoritePlaylist
import com.islamsenegal.db.FavoriteTrack
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoritesViewModel(
    private val favoriteRepository: FavoriteRepository,
    private val playerController: AudioPlayerController,
    private val writtenFavorites: WrittenFatwaFavoriteRepository,
) : ViewModel() {
    val writtenFatawa: StateFlow<List<WrittenFatwaSummary>> =
        writtenFavorites.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun removeWrittenFatwa(id: Int) {
        viewModelScope.launch { writtenFavorites.remove(id) }
    }

    val favorites: StateFlow<List<AudioTrack>> =
        favoriteRepository
            .getAllFavorites()
            .map { list -> list.map { it.toAudioTrack() } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<FavoritePlaylist>> =
        favoriteRepository
            .getFavoritePlaylists()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onTrackClicked(
        track: AudioTrack,
        allTracks: List<AudioTrack>,
        index: Int,
    ) {
        val playerTracks = allTracks.map { it.toPlayerTrack() }
        playerController.loadQueue(playerTracks, startIndex = index)
    }

    fun removePlaylist(id: Int) {
        viewModelScope.launch {
            favoriteRepository.removeFavoritePlaylist(id)
        }
    }

    fun removeFavorite(id: Int) {
        viewModelScope.launch {
            favoriteRepository.removeFavorite(id)
        }
    }
}

private fun FavoriteTrack.toAudioTrack(): AudioTrack =
    AudioTrack(
        id = id.toInt(),
        title = title,
        description = description,
        imageUrl = imageUrl,
        audioUrl = audioUrl,
        sdAudioUrl = sdAudioUrl,
        duration = duration?.toInt(),
        author = Author(fullname = authorName, photo = authorPhoto),
        category = Category(name = categoryName),
        createdAt = createdAt,
    )

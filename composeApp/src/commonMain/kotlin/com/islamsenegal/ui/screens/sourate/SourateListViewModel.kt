package com.islamsenegal.ui.screens.sourate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.islamsenegal.data.models.Track
import com.islamsenegal.data.repository.PlaylistRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.flow.Flow

class SourateListViewModel(
    private val playlistId: Int,
    playlistRepository: PlaylistRepository,
    private val playerController: AudioPlayerController,
) : ViewModel() {
    val tracks: Flow<PagingData<Track>> =
        playlistRepository
            .getPlaylistTracks(playlistId)
            .cachedIn(viewModelScope)

    // Queue the loaded tracks so playback carries on to the next recitation.
    fun onTrackClicked(
        tracks: List<Track>,
        index: Int,
        reciter: String,
    ) {
        if (index !in tracks.indices) return
        playerController.loadQueue(tracks.map { it.toPlayerTrack(artist = reciter) }, startIndex = index)
    }
}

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

    fun onTrackClicked(
        track: Track,
        coverUrl: String?,
    ) {
        playerController.loadTrack(track.toPlayerTrack(coverUrl))
    }
}

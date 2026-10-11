package com.islamsenegal.ui.screens.postlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.flow.Flow

class PostListViewModel(
    trackRepository: TrackRepository,
    private val playerController: AudioPlayerController,
) : ViewModel() {
    val tracks: Flow<PagingData<AudioTrack>> =
        trackRepository
            .getLatestTracks()
            .cachedIn(viewModelScope)

    fun onTrackClicked(
        track: AudioTrack,
        allVisibleTracks: List<AudioTrack>,
        index: Int,
    ) {
        val playerTracks = allVisibleTracks.map { it.toPlayerTrack() }
        playerController.loadQueue(playerTracks, startIndex = index)
    }
}

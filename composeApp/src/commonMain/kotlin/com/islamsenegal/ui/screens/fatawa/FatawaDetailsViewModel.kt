package com.islamsenegal.ui.screens.fatawa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.flow.Flow

class FatawaDetailsViewModel(
    private val tagId: Int,
    trackRepository: TrackRepository,
    private val playerController: AudioPlayerController,
) : ViewModel() {
    val tracks: Flow<PagingData<AudioTrack>> =
        trackRepository
            .getFatawaDetails(tagId)
            .cachedIn(viewModelScope)

    fun onTrackClicked(track: AudioTrack) {
        playerController.loadTrack(track.toPlayerTrack())
    }
}

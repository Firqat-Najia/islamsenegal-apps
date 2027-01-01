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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart

class PostListViewModel(
    trackRepository: TrackRepository,
    private val playerController: AudioPlayerController,
) : ViewModel() {
    private val saved = MutableStateFlow<List<AudioTrack>>(emptyList())
    val savedTracks = saved.asStateFlow()
    val tracks: Flow<PagingData<AudioTrack>> =
        trackRepository
            .getLatestTracks()
            .onStart { saved.value = trackRepository.savedLatestTracks() }
            .cachedIn(viewModelScope)

    fun onTrackClicked(
        allVisibleTracks: List<AudioTrack>,
        selected: AudioTrack,
        downloadedIds: Set<Int>?,
    ) {
        val tracks = downloadedIds?.let { ids -> allVisibleTracks.filter { it.id in ids } } ?: allVisibleTracks
        val index = tracks.indexOf(selected)
        if (index < 0) return
        val playerTracks = tracks.map { it.toPlayerTrack() }
        playerController.loadQueue(playerTracks, startIndex = index)
    }
}

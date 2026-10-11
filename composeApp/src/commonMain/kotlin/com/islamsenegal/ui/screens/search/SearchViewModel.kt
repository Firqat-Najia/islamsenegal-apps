package com.islamsenegal.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val trackRepository: TrackRepository,
    private val playerController: AudioPlayerController,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val tracks: Flow<PagingData<AudioTrack>> =
        _query
            .debounce(400L)
            .distinctUntilChanged()
            .flatMapLatest { q ->
                if (q.length < 2) {
                    flowOf(PagingData.empty())
                } else {
                    trackRepository.searchTracks(q)
                }
            }.cachedIn(viewModelScope)

    fun onQueryChange(query: String) {
        _query.value = query
    }

    fun onTrackClicked(
        track: AudioTrack,
        allVisibleTracks: List<AudioTrack>,
        index: Int,
    ) {
        val playerTracks = allVisibleTracks.map { it.toPlayerTrack() }
        playerController.loadQueue(playerTracks, startIndex = index)
    }
}

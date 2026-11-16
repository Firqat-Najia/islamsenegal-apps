package com.islamsenegal.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.WrittenFatwaSummary
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.data.repository.WrittenFatwaRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import com.islamsenegal.ui.components.common.ContentKind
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val trackRepository: TrackRepository,
    private val playerController: AudioPlayerController,
    private val writtenRepository: WrittenFatwaRepository,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    // Only the query is debounced; the segment switches at once and never on its own.
    // Trimmed once, so both segments apply the same two-character rule.
    private val term = _query.map { it.trim() }.debounce(400L).distinctUntilChanged()

    private val _kind = MutableStateFlow(ContentKind.Audio)
    val kind: StateFlow<ContentKind> = _kind.asStateFlow()

    private val _counts = MutableStateFlow<Map<ContentKind, Int>>(emptyMap())

    /** Result counts per segment, from each endpoint's total; a segment is absent until its first page arrives. */
    val counts: StateFlow<Map<ContentKind, Int>> = _counts.asStateFlow()

    val tracks: Flow<PagingData<AudioTrack>> =
        term
            .flatMapLatest { q ->
                _counts.update { it - ContentKind.Audio }
                if (q.length < 2) {
                    flowOf(PagingData.empty())
                } else {
                    trackRepository.searchTracks(q) { total -> _counts.update { it + (ContentKind.Audio to total) } }
                }
            }.cachedIn(viewModelScope)

    val writtenFatawa: Flow<PagingData<WrittenFatwaSummary>> =
        term
            .flatMapLatest { q ->
                _counts.update { it - ContentKind.Written }
                if (q.length < 2) {
                    flowOf(PagingData.empty())
                } else {
                    writtenRepository.search(q) { total -> _counts.update { it + (ContentKind.Written to total) } }
                }
            }.cachedIn(viewModelScope)

    fun onKindChange(kind: ContentKind) {
        _kind.value = kind
    }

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

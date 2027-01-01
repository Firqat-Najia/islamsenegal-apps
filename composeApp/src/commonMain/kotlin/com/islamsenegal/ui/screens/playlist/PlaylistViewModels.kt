package com.islamsenegal.ui.screens.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import com.islamsenegal.data.models.PlayablePlaylist
import com.islamsenegal.data.repository.PlaylistRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class PlaylistLibraryViewModel(
    playlistRepository: PlaylistRepository,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    val playlists =
        query
            .map { it.trim() }
            .distinctUntilChanged()
            .debounce { if (it.isEmpty()) 0L else 300L }
            .flatMapLatest { playlistRepository.getPlaylistLibrary(it) }
            .cachedIn(viewModelScope)

    fun updateQuery(value: String) {
        _query.value = value
    }
}

sealed interface PlaylistDetailState {
    data object Loading : PlaylistDetailState

    data class Failed(
        val error: Throwable,
    ) : PlaylistDetailState

    data class Loaded(
        val detail: PlayablePlaylist,
        val isRefreshing: Boolean = false,
        val refreshError: Throwable? = null,
    ) : PlaylistDetailState
}

class PlaylistDetailViewModel(
    private val playlistId: Int,
    private val playlistRepository: PlaylistRepository,
    private val player: AudioPlayerController,
    private val fromQuran: Boolean,
) : ViewModel() {
    private val _state = MutableStateFlow<PlaylistDetailState>(PlaylistDetailState.Loading)
    val state = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun load() {
        if (loadJob?.isActive == true) return
        val previous = _state.value as? PlaylistDetailState.Loaded
        _state.value = previous?.copy(isRefreshing = true, refreshError = null) ?: PlaylistDetailState.Loading
        loadJob =
            viewModelScope.launch {
                val visible =
                    previous ?: playlistRepository.savedPlaylist(playlistId)?.let {
                        PlaylistDetailState.Loaded(it, isRefreshing = true)
                    }
                if (previous == null && visible != null) _state.value = visible
                _state.value =
                    try {
                        PlaylistDetailState.Loaded(playlistRepository.getPlayablePlaylist(playlistId))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        visible?.copy(isRefreshing = false, refreshError = e) ?: PlaylistDetailState.Failed(e)
                    }
            }
    }

    fun playFrom(
        index: Int,
        downloadedIds: Set<Int>? = null,
    ) {
        val detail = (_state.value as? PlaylistDetailState.Loaded)?.detail ?: return
        val selected = detail.tracks.getOrNull(index) ?: return
        val tracks = downloadedIds?.let { ids -> detail.tracks.filter { it.id in ids } } ?: detail.tracks
        val start = tracks.indexOf(selected)
        if (start < 0) return
        val queue =
            tracks.map { track ->
                val playerTrack = track.toPlayerTrack()
                if (fromQuran) playerTrack.copy(artist = detail.title) else playerTrack
            }
        player.loadQueue(queue, startIndex = start)
    }
}

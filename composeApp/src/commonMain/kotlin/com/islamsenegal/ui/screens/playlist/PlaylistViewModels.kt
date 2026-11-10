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
    ) : PlaylistDetailState
}

class PlaylistDetailViewModel(
    private val playlistId: Int,
    private val playlistRepository: PlaylistRepository,
    private val player: AudioPlayerController,
) : ViewModel() {
    private val _state = MutableStateFlow<PlaylistDetailState>(PlaylistDetailState.Loading)
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = PlaylistDetailState.Loading
        viewModelScope.launch {
            _state.value =
                try {
                    PlaylistDetailState.Loaded(playlistRepository.getPlayablePlaylist(playlistId))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    PlaylistDetailState.Failed(e)
                }
        }
    }

    fun playFrom(index: Int) {
        val tracks = (_state.value as? PlaylistDetailState.Loaded)?.detail?.tracks.orEmpty()
        if (index !in tracks.indices) return
        player.loadQueue(
            tracks.map { track ->
                track.toPlayerTrack().copy(durationMs = track.duration?.toLong() ?: 0L)
            },
            startIndex = index,
        )
    }
}

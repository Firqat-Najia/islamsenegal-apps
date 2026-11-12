package com.islamsenegal.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.history.ListeningHistoryRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val repository: ListeningHistoryRepository,
    private val tracks: TrackRepository,
    private val player: AudioPlayerController,
) : ViewModel() {
    val entries = repository.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val replayErrors = MutableSharedFlow<Unit>()
    private var replayJob: Job? = null

    fun play(trackId: Int) {
        replayJob?.cancel()
        replayJob =
            viewModelScope.launch {
                try {
                    val track = tracks.getTrack(trackId).toPlayerTrack()
                    coroutineContext.ensureActive()
                    player.loadTrack(track)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    replayErrors.emit(Unit)
                }
            }
    }

    fun remove(trackId: Int) = viewModelScope.launch(Dispatchers.IO) { repository.remove(trackId) }

    fun clear() = viewModelScope.launch(Dispatchers.IO) { repository.clear() }
}

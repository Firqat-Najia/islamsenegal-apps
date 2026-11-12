package com.islamsenegal.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamsenegal.history.HistoryReplay
import com.islamsenegal.history.HistoryReplayError
import com.islamsenegal.history.ListeningHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val repository: ListeningHistoryRepository,
    private val replay: HistoryReplay,
) : ViewModel() {
    val entries = repository.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val replayErrors = MutableSharedFlow<HistoryReplayError>()
    private var replayJob: Job? = null

    fun play(trackId: Int) {
        replayJob?.cancel()
        replayJob =
            viewModelScope.launch {
                replay.play(trackId)?.let { replayErrors.emit(it) }
            }
    }

    fun remove(trackId: Int) = viewModelScope.launch(Dispatchers.IO) { repository.remove(trackId) }

    fun clear() = viewModelScope.launch(Dispatchers.IO) { repository.clear() }
}

package com.islamsenegal.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.structuralEqualityPolicy
import com.islamsenegal.db.ListeningHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

val LocalListeningHistory = compositionLocalOf<State<Map<Long, ListeningHistory>>> { mutableStateOf(emptyMap()) }

@Composable
fun ProvideListeningHistory(
    repository: ListeningHistoryRepository,
    content: @Composable () -> Unit,
) {
    val index = remember(repository) { repository.observe().map { rows -> rows.associateBy { it.trackId } }.flowOn(Dispatchers.IO) }
    val history = index.collectAsState(emptyMap())
    CompositionLocalProvider(LocalListeningHistory provides history, content = content)
}

@Composable
fun listeningHistoryEntry(trackId: Int?): ListeningHistory? {
    val history = LocalListeningHistory.current
    // A checkpoint update only invalidates rows whose own entry changed.
    return remember(history, trackId) {
        derivedStateOf(structuralEqualityPolicy()) { trackId?.let { history.value[it.toLong()] } }
    }.value
}

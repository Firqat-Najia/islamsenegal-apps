package com.islamsenegal.ui.screens.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.islamsenegal.db.ListeningHistory
import com.islamsenegal.history.HistoryReplayError
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.history_needs_connection
import com.islamsenegal.shared.history_temporary_error
import com.islamsenegal.shared.history_unavailable
import com.islamsenegal.shared.recently_listened
import com.islamsenegal.shared.see_all
import com.islamsenegal.ui.screens.playlist.PlaylistArtwork
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HistoryShelf(
    entries: List<ListeningHistory>,
    onSeeAll: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.recently_listened),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        TextButton(onClick = onSeeAll) { Text(stringResource(Res.string.see_all)) }
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(entries.take(10), key = { it.trackId }) { entry ->
            Card(
                onClick = { onPlay(entry.trackId.toInt()) },
                modifier = Modifier.width(160.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                PlaylistArtwork(entry.artworkUrl, Modifier.fillMaxWidth().aspectRatio(1f))
                Column(Modifier.padding(12.dp)) {
                    HistoryLabels(entry)
                }
            }
        }
    }
}

@Composable
internal fun HistoryRow(
    entry: ListeningHistory,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onPlay).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaylistArtwork(entry.artworkUrl, Modifier.size(56.dp))
        Column(Modifier.weight(1f)) { HistoryLabels(entry) }
    }
}

@Composable
private fun HistoryLabels(entry: ListeningHistory) {
    Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    if (entry.speaker.isNotBlank()) {
        Text(
            entry.speaker,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun HistorySnackbar(viewModel: HistoryViewModel) {
    val state = remember { SnackbarHostState() }
    val connectionMessage = stringResource(Res.string.history_needs_connection)
    val unavailableMessage = stringResource(Res.string.history_unavailable)
    val temporaryMessage = stringResource(Res.string.history_temporary_error)
    LaunchedEffect(viewModel, connectionMessage, unavailableMessage, temporaryMessage) {
        viewModel.replayErrors.collect { error ->
            state.showSnackbar(
                when (error) {
                    HistoryReplayError.NEEDS_CONNECTION -> connectionMessage
                    HistoryReplayError.UNAVAILABLE -> unavailableMessage
                    HistoryReplayError.TEMPORARY -> temporaryMessage
                },
            )
        }
    }
    SnackbarHost(state)
}

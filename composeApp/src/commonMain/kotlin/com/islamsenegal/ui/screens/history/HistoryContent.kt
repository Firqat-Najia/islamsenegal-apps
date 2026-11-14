package com.islamsenegal.ui.screens.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.islamsenegal.db.ListeningHistory
import com.islamsenegal.history.HistoryReplayError
import com.islamsenegal.history.ListeningHistoryProgress
import com.islamsenegal.history.resumeProgress
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.history_minutes_left
import com.islamsenegal.shared.history_needs_connection
import com.islamsenegal.shared.history_temporary_error
import com.islamsenegal.shared.history_unavailable
import com.islamsenegal.shared.recently_listened
import com.islamsenegal.shared.see_all
import com.islamsenegal.ui.screens.playlist.PlaylistArtwork
import com.islamsenegal.ui.util.localizedNumber
import org.jetbrains.compose.resources.pluralStringResource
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
            val progress = entry.resumeProgress()
            val timeLeft = historyTimeLeft(progress)
            Card(
                onClick = { onPlay(entry.trackId.toInt()) },
                modifier = Modifier.width(160.dp).semantics { if (timeLeft != null) stateDescription = timeLeft },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                PlaylistArtwork(entry.artworkUrl, Modifier.fillMaxWidth().aspectRatio(1f))
                Column(Modifier.padding(12.dp)) {
                    HistoryLabels(entry, progress, timeLeft, alignCard = true)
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
    val progress = entry.resumeProgress()
    val timeLeft = historyTimeLeft(progress)
    Row(
        modifier
            .fillMaxWidth()
            .semantics { if (timeLeft != null) stateDescription = timeLeft }
            .clickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaylistArtwork(entry.artworkUrl, Modifier.size(56.dp))
        Column(Modifier.weight(1f)) { HistoryLabels(entry, progress, timeLeft) }
    }
}

@Composable
private fun HistoryLabels(
    entry: ListeningHistory,
    progress: ListeningHistoryProgress?,
    timeLeft: String?,
    alignCard: Boolean = false,
) {
    Text(
        entry.title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        minLines = if (alignCard) 2 else 1,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    if (alignCard || entry.speaker.isNotBlank()) {
        Text(
            entry.speaker,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            minLines = if (alignCard) 2 else 1,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (alignCard || progress != null) {
        Column(
            Modifier.fillMaxWidth().padding(top = 8.dp).clearAndSetSemantics {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp)) {
                if (progress != null) {
                    // Match the time axis in the player, even when the interface is RTL.
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        LinearProgressIndicator(
                            progress = { progress.fraction },
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                        )
                    }
                }
            }
            Text(
                text = timeLeft.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun historyTimeLeft(progress: ListeningHistoryProgress?): String? =
    progress?.let {
        pluralStringResource(Res.plurals.history_minutes_left, it.minutesLeft, localizedNumber(it.minutesLeft))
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

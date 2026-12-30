package com.islamsenegal.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.islamsenegal.data.models.webAddress
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.PlayerState
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.RepeatMode
import com.islamsenegal.player.upcomingTrackIndices
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.close
import com.islamsenegal.shared.pause
import com.islamsenegal.shared.play
import com.islamsenegal.shared.player_current_track
import com.islamsenegal.shared.player_current_track_repeats
import com.islamsenegal.shared.player_queue_repeats
import com.islamsenegal.shared.player_up_next
import com.islamsenegal.shared.player_up_next_empty
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerQueueSheet(
    player: AudioPlayerController,
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val queue by player.queue.collectAsState()
    val currentIndex by player.currentIndex.collectAsState()
    val repeatMode by player.repeatMode.collectAsState()
    val playing by player.isPlaying.collectAsState()
    val status by player.playerState.collectAsState()
    val upcoming = remember(queue.size, currentIndex, repeatMode) { upcomingTrackIndices(queue.size, currentIndex, repeatMode) }
    val listState = rememberLazyListState()
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 640.dp,
        containerColor = colors.surface,
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.player_up_next),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.close))
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                queue.getOrNull(currentIndex)?.let { track ->
                    item {
                        Text(
                            text = stringResource(Res.string.player_current_track),
                            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                        )
                        QueueTrackRow(track) {
                            CurrentTrackToggle(status, playing, player::togglePlayPause)
                        }
                        HorizontalDivider(Modifier.padding(top = 8.dp, bottom = 4.dp))
                    }
                }
                if (upcoming.isEmpty() || repeatMode == RepeatMode.ALL) {
                    item {
                        val message =
                            when (repeatMode) {
                                RepeatMode.ONE -> Res.string.player_current_track_repeats
                                RepeatMode.ALL -> Res.string.player_queue_repeats
                                RepeatMode.OFF -> Res.string.player_up_next_empty
                            }
                        Text(
                            text = stringResource(message),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                items(upcoming, key = { it }) { index ->
                    val track = queue[index]
                    QueueTrackRow(track, onPlay = {
                        if (player.currentIndex.value != index && player.queue.value.getOrNull(index) == track) {
                            player.playQueueItem(index)
                            listState.requestScrollToItem(0)
                        }
                    })
                }
            }
        }
    }
}

@Composable
private fun QueueTrackRow(
    track: PlayerTrack,
    onPlay: (() -> Unit)? = null,
    current: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val action =
        if (onPlay == null) {
            Modifier.background(colors.secondaryContainer).semantics(mergeDescendants = true) {}
        } else {
            Modifier.clickable(onClickLabel = stringResource(Res.string.play), role = Role.Button, onClick = onPlay)
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .then(action)
                .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = webAddress(track.artworkUrl),
            contentDescription = null,
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(colors.surfaceVariant),
            contentScale = ContentScale.Crop,
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (track.artist.isNotBlank()) {
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onPlay != null) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.primary)
        }
        current?.invoke()
    }
}

@Composable
private fun CurrentTrackToggle(
    status: PlayerState,
    playing: Boolean,
    onToggle: () -> Unit,
) {
    if (status == PlayerState.LOADING) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
    } else {
        IconButton(onClick = onToggle) {
            Icon(
                imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringResource(if (playing) Res.string.pause else Res.string.play),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

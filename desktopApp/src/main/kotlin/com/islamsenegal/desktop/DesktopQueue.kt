package com.islamsenegal.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

@Composable
internal fun DesktopQueueLayout(
    player: AudioPlayerController,
    queueOpen: Boolean,
    onClose: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    BoxWithConstraints(modifier) {
        val dockQueue = maxWidth >= 1080.dp
        Row(Modifier.fillMaxSize()) {
            content()
            if (queueOpen && dockQueue) {
                VerticalDivider(color = desktopColors.sidebarDivider)
                DesktopQueuePanel(player, onClose, onFocusChange, Modifier.width(320.dp).fillMaxHeight())
            }
        }
        if (queueOpen && !dockQueue) {
            DesktopQueuePanel(
                player = player,
                onClose = onClose,
                onFocusChange = onFocusChange,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 12.dp)
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .height(minOf(maxHeight, 440.dp)),
                floating = true,
            )
        }
    }
}

@Composable
private fun DesktopQueuePanel(
    player: AudioPlayerController,
    onClose: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier,
    floating: Boolean = false,
) {
    val queue by player.queue.collectAsState()
    val currentIndex by player.currentIndex.collectAsState()
    val repeatMode by player.repeatMode.collectAsState()
    val playing by player.isPlaying.collectAsState()
    val status by player.playerState.collectAsState()
    val upcoming = remember(queue.size, currentIndex, repeatMode) { upcomingTrackIndices(queue.size, currentIndex, repeatMode) }
    val listState = rememberLazyListState()
    val closeFocus = remember { FocusRequester() }
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        color = colors.surface,
        shape = if (floating) RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp) else RectangleShape,
        border = if (floating) BorderStroke(1.dp, desktopColors.cardBorder) else null,
    ) {
        Column(Modifier.onFocusChanged { onFocusChange(it.hasFocus) }.focusGroup()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.player_up_next),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                var closeFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = onClose,
                    modifier =
                        Modifier
                            .focusRequester(closeFocus)
                            .onFocusVisibleChanged { closeFocused = it }
                            .border(2.dp, if (closeFocused) colors.onSurface else Color.Transparent, CircleShape)
                            .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.close), modifier = Modifier.size(20.dp))
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                queue.getOrNull(currentIndex)?.let { track ->
                    item {
                        Text(
                            text = stringResource(Res.string.player_current_track),
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                        )
                        QueueTrackRow(track) {
                            CurrentTrackToggle(status, playing, player::togglePlayPause)
                        }
                        HorizontalDivider(Modifier.padding(top = 8.dp, bottom = 4.dp), color = desktopColors.sidebarDivider)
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
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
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
    LaunchedEffect(Unit) { closeFocus.requestFocus() }
}

@Composable
private fun QueueTrackRow(
    track: PlayerTrack,
    onPlay: (() -> Unit)? = null,
    current: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    var focused by remember { mutableStateOf(false) }
    val action =
        if (onPlay == null) {
            Modifier.background(colors.secondaryContainer, shape).semantics(mergeDescendants = true) {}
        } else {
            Modifier
                .onFocusVisibleChanged { focused = it }
                .border(2.dp, if (focused) colors.onSurface else Color.Transparent, shape)
                .clip(shape)
                .clickable(onClickLabel = stringResource(Res.string.play), role = Role.Button, onClick = onPlay)
                .pointerHoverIcon(PointerIcon.Hand)
        }
    Row(
        modifier = Modifier.fillMaxWidth().then(action).padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(track.artworkUrl, Modifier.size(40.dp), placeholderTitle = track.title)
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (track.artist.isNotBlank()) {
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onPlay != null) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.primary)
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
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        }
        return
    }
    val label = stringResource(if (playing) Res.string.pause else Res.string.play)
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    DesktopTooltip(label) {
        IconButton(
            onClick = onToggle,
            modifier =
                Modifier
                    .size(34.dp)
                    .onFocusVisibleChanged { focused = it }
                    .border(2.dp, if (focused) colors.onSurface else Color.Transparent, CircleShape)
                    .pointerHoverIcon(PointerIcon.Hand),
        ) {
            Icon(
                imageVector = if (playing) DesktopIcons.Pause else Icons.Default.PlayArrow,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
                tint = colors.primary,
            )
        }
    }
}

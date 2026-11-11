package com.islamsenegal.ui.components.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.PlayerState
import com.islamsenegal.player.RepeatMode
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.back_30_seconds
import com.islamsenegal.shared.pause
import com.islamsenegal.shared.play
import com.islamsenegal.shared.player_error
import com.islamsenegal.shared.retry_text
import com.islamsenegal.shared.skip_next
import com.islamsenegal.shared.skip_previous
import com.islamsenegal.ui.app.GoldAccent
import com.islamsenegal.ui.app.GreenDark
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MiniPlayerBar(
    playerController: AudioPlayerController,
    onExpandClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val currentTrack by playerController.currentTrack.collectAsState()
    val isPlaying by playerController.isPlaying.collectAsState()
    val progressMs by playerController.progressMs.collectAsState()
    val durationMs by playerController.durationMs.collectAsState()
    val playerState by playerController.playerState.collectAsState()

    val queue by playerController.queue.collectAsState()
    val currentIndex by playerController.currentIndex.collectAsState()
    val repeatMode by playerController.repeatMode.collectAsState()

    val previousIndex =
        when {
            currentIndex in 1..queue.lastIndex -> currentIndex - 1
            currentIndex == 0 && queue.size > 1 && repeatMode == RepeatMode.ALL -> queue.lastIndex
            else -> null
        }
    val nextIndex =
        when {
            currentIndex in 0 until queue.lastIndex -> currentIndex + 1
            currentIndex == queue.lastIndex && queue.size > 1 && repeatMode == RepeatMode.ALL -> 0
            else -> null
        }
    val previousLabel = stringResource(Res.string.skip_previous)
    val nextLabel = stringResource(Res.string.skip_next)

    val isVisible = currentTrack != null && playerState != PlayerState.IDLE
    val failed = playerState == PlayerState.ERROR

    val rawProgress = if (durationMs > 0) progressMs.toFloat() / durationMs.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
    )

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
        modifier = modifier,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            // Floating card — green background
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = Color.Black.copy(alpha = 0.1f),
                            spotColor = Color.Black.copy(alpha = 0.08f),
                        ).clip(RoundedCornerShape(16.dp))
                        .background(GreenDark)
                        .clickable(onClick = onExpandClick)
                        .semantics {
                            customActions =
                                buildList {
                                    previousIndex?.let { index ->
                                        add(
                                            CustomAccessibilityAction(previousLabel) {
                                                playerController.seekToQueueItem(index)
                                                true
                                            },
                                        )
                                    }
                                    nextIndex?.let { index ->
                                        add(
                                            CustomAccessibilityAction(nextLabel) {
                                                playerController.seekToQueueItem(index)
                                                true
                                            },
                                        )
                                    }
                                }
                        },
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    // Progress bar at top — gold on translucent white
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .background(Color.White.copy(alpha = 0.2f)),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(animatedProgress)
                                    .height(5.dp)
                                    .background(
                                        GoldAccent,
                                        RoundedCornerShape(bottomEnd = 3.dp),
                                    ),
                        )
                    }
                }

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier =
                            Modifier
                                .weight(1f)
                                .pointerInput(playerController, currentTrack?.id, previousIndex, nextIndex) {
                                    if (previousIndex == null && nextIndex == null) return@pointerInput

                                    val swipeThreshold = 24.dp.toPx()
                                    var dragDistance = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { dragDistance = 0f },
                                        onDragEnd = {
                                            when {
                                                dragDistance <= -swipeThreshold -> nextIndex
                                                dragDistance >= swipeThreshold -> previousIndex
                                                else -> null
                                            }?.let(playerController::seekToQueueItem)
                                        },
                                        onHorizontalDrag = { _, distance -> dragDistance += distance },
                                    )
                                },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Artwork — rounded square
                        currentTrack?.artworkUrl?.let { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = null,
                                modifier =
                                    Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop,
                            )
                            Spacer(Modifier.width(12.dp))
                        }

                        // Title and artist
                        Column(
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = currentTrack?.title ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                color = Color.White,
                                modifier =
                                    Modifier.basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        repeatDelayMillis = 2000,
                                        initialDelayMillis = 3000,
                                        velocity = 30.dp,
                                    ),
                            )
                            val subtitle = if (failed) stringResource(Res.string.player_error) else currentTrack?.artist
                            if (!subtitle.isNullOrBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    color = Color.White.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Back 30 seconds button
                            IconButton(
                                onClick = { playerController.seekBack() },
                                modifier = Modifier.size(42.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Replay30,
                                    contentDescription = stringResource(Res.string.back_30_seconds),
                                    tint = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(24.dp),
                                )
                            }

                            // Play/pause button — white circle with green icon
                            IconButton(
                                onClick = { playerController.togglePlayPause() },
                                modifier =
                                    Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                colors =
                                    IconButtonDefaults.iconButtonColors(
                                        contentColor = GreenDark,
                                    ),
                            ) {
                                Icon(
                                    imageVector =
                                        when {
                                            failed -> Icons.Default.Refresh
                                            isPlaying -> Icons.Default.Pause
                                            else -> Icons.Default.PlayArrow
                                        },
                                    contentDescription =
                                        stringResource(
                                            when {
                                                failed -> Res.string.retry_text
                                                isPlaying -> Res.string.pause
                                                else -> Res.string.play
                                            },
                                        ),
                                    modifier = Modifier.size(24.dp),
                                )
                            }

                            // Skip next button
                            IconButton(
                                onClick = { playerController.skipToNext() },
                                modifier = Modifier.size(42.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = stringResource(Res.string.skip_next),
                                    tint = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

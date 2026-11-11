package com.islamsenegal.ui.components.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.RepeatMode
import kotlinx.coroutines.flow.first

internal data class PlayerTrackNavigation(
    val index: Int,
    val queue: List<PlayerTrack>,
    val repeatAll: Boolean,
) {
    private val lastIndex = queue.lastIndex

    val previousIndex =
        when {
            index in 1..lastIndex -> index - 1
            index == 0 && lastIndex > 0 && repeatAll -> lastIndex
            else -> null
        }

    val nextIndex =
        when {
            index in 0 until lastIndex -> index + 1
            index == lastIndex && lastIndex > 0 && repeatAll -> 0
            else -> null
        }
}

@Composable
internal fun playerTrackNavigation(controller: AudioPlayerController): PlayerTrackNavigation {
    val queue by controller.queue.collectAsState()
    val index by controller.currentIndex.collectAsState()
    val repeatMode by controller.repeatMode.collectAsState()
    return PlayerTrackNavigation(index, queue, repeatMode == RepeatMode.ALL)
}

private data class TrackFrame(
    val track: PlayerTrack?,
    val navigation: PlayerTrackNavigation,
) {
    val key = track to navigation.index
}

@Composable
internal fun PlayerTrackTransition(
    controller: AudioPlayerController,
    track: PlayerTrack?,
    navigation: PlayerTrackNavigation,
    modifier: Modifier = Modifier,
    swipeEnabled: Boolean = true,
    content: @Composable (PlayerTrack?, Boolean) -> Unit,
) {
    val slideDistance = with(LocalDensity.current) { 24.dp.roundToPx() }
    val frame = TrackFrame(track, navigation)
    var swipedTo by remember(controller) { mutableStateOf<Pair<PlayerTrack, Int>?>(null) }
    LaunchedEffect(frame.key) { swipedTo = null }

    AnimatedContent(
        targetState = frame,
        modifier = modifier,
        contentKey = { it.key },
        transitionSpec = {
            if (targetState.key == swipedTo) {
                return@AnimatedContent (EnterTransition.None togetherWith ExitTransition.None).using(null)
            }

            val from = initialState.navigation
            val to = targetState.navigation.index
            val distance =
                when {
                    initialState.track == null || targetState.track == null -> 0
                    to == from.nextIndex && to != from.previousIndex -> slideDistance
                    to == from.previousIndex && to != from.nextIndex -> -slideDistance
                    // Both directions reach the same item in a repeating two-track queue.
                    else -> 0
                }

            val enter =
                fadeIn(tween(durationMillis = 160, delayMillis = 60)) +
                    slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { distance }
            val exit = fadeOut(tween(100)) + slideOutHorizontally(tween(100)) { -distance / 2 }
            (enter togetherWith exit).using(SizeTransform(clip = false) { _, _ -> tween(220) })
        },
        label = "Track change",
    ) { displayed ->
        TrackPager(
            frame = displayed,
            active = displayed.key == frame.key,
            swipeEnabled = swipeEnabled,
            onSettled = { index, selected ->
                if (controller.currentIndex.value == displayed.navigation.index &&
                    controller.currentTrack.value == displayed.track &&
                    controller.queue.value.getOrNull(index) == selected
                ) {
                    swipedTo = selected to index
                    controller.seekToQueueItem(index)
                }
            },
            content = content,
        )
    }
}

@Composable
private fun TrackPager(
    frame: TrackFrame,
    active: Boolean,
    swipeEnabled: Boolean,
    onSettled: (Int, PlayerTrack) -> Unit,
    content: @Composable (PlayerTrack?, Boolean) -> Unit,
) {
    val navigation = frame.navigation
    val pageIndices = listOfNotNull(navigation.previousIndex, navigation.index, navigation.nextIndex)
    val centerPage = if (navigation.previousIndex == null) 0 else 1
    val hiddenSemantics = Modifier.clearAndSetSemantics { hideFromAccessibility() }

    if (frame.track == null || pageIndices.size == 1) {
        Box(modifier = if (active) Modifier else hiddenSemantics) {
            content(frame.track, active)
        }
        return
    }

    key(centerPage) {
        val pager = rememberPagerState(initialPage = centerPage) { pageIndices.size }
        if (active) {
            LaunchedEffect(pager, frame) {
                val page = snapshotFlow { pager.settledPage }.first { it != centerPage }
                val index = pageIndices[page]
                navigation.queue.getOrNull(index)?.let { onSettled(index, it) }
            }
        }

        HorizontalPager(
            state = pager,
            beyondViewportPageCount = 1,
            pageSpacing = 8.dp,
            reverseLayout = LocalLayoutDirection.current == LayoutDirection.Rtl,
            userScrollEnabled = active && swipeEnabled,
            flingBehavior = PagerDefaults.flingBehavior(state = pager, snapPositionalThreshold = 0.30f),
            verticalAlignment = Alignment.Top,
        ) { page ->
            val isCurrent = page == centerPage
            val isActive = active && isCurrent
            Box(modifier = if (isActive) Modifier else hiddenSemantics) {
                content(if (isCurrent) frame.track else navigation.queue.getOrNull(pageIndices[page]), isActive)
            }
        }
    }
}

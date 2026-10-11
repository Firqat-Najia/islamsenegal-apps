package com.islamsenegal.ui.components.common

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.islamsenegal.ui.app.GoldAccent

@Composable
fun EqualizerAnimation(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = GoldAccent,
    size: Dp = 18.dp,
) {
    val transition = rememberInfiniteTransition()

    val bar1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 340, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.8f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 420, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.9f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 500, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
    )
    val bar4 by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 560, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
    )

    // When paused, use static heights
    val heights =
        if (isPlaying) {
            listOf(bar1, bar2, bar3, bar4)
        } else {
            listOf(0.4f, 0.25f, 0.5f, 0.35f)
        }

    Canvas(modifier = modifier.size(size)) {
        val barCount = 4
        val gap = this.size.width * 0.12f
        val barWidth = (this.size.width - gap * (barCount - 1)) / barCount
        val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)

        heights.forEachIndexed { index, heightFraction ->
            val barHeight = this.size.height * heightFraction
            val x = index * (barWidth + gap)
            val y = this.size.height - barHeight

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = cornerRadius,
            )
        }
    }
}

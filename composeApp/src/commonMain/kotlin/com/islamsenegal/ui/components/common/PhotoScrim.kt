package com.islamsenegal.ui.components.common

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.islamsenegal.ui.app.DarkBackground

/**
 * Dark scrim behind white text laid over a photo. It fades in over [fade], so the element's top padding
 * should be at least [fade]; from there down it is opaque enough (0.62) for white text to keep 4.5:1
 * even over a white photo.
 */
fun Modifier.photoTextScrim(fade: Dp = 24.dp): Modifier =
    drawBehind {
        val fadeEnd = (fade.toPx() / size.height).coerceIn(0f, 1f)
        drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent,
                fadeEnd to DarkBackground.copy(alpha = 0.62f),
                1f to DarkBackground.copy(alpha = 0.85f),
            ),
        )
    }

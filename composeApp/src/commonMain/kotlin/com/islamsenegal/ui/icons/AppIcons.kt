package com.islamsenegal.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom icon definitions for icons not in material-icons-core.
 * This avoids pulling in the massive materialIconsExtended library.
 */
object AppIcons {
    val Pause: ImageVector by lazy {
        ImageVector
            .Builder(
                name = "Pause",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(6f, 19f)
                    horizontalLineToRelative(4f)
                    verticalLineTo(5f)
                    horizontalLineTo(6f)
                    verticalLineToRelative(14f)
                    close()
                    moveTo(14f, 5f)
                    verticalLineToRelative(14f)
                    horizontalLineToRelative(4f)
                    verticalLineTo(5f)
                    horizontalLineToRelative(-4f)
                    close()
                }
            }.build()
    }

    val SkipNext: ImageVector by lazy {
        ImageVector
            .Builder(
                name = "SkipNext",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(6f, 18f)
                    lineToRelative(8.5f, -6f)
                    lineTo(6f, 6f)
                    verticalLineToRelative(12f)
                    close()
                    moveTo(16f, 6f)
                    verticalLineToRelative(12f)
                    horizontalLineToRelative(2f)
                    verticalLineTo(6f)
                    horizontalLineToRelative(-2f)
                    close()
                }
            }.build()
    }

    val MenuBookFilled: ImageVector by lazy {
        ImageVector
            .Builder(
                name = "MenuBookFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(21f, 5f)
                    curveToRelative(-1.11f, -0.35f, -2.33f, -0.5f, -3.5f, -0.5f)
                    curveToRelative(-1.95f, 0f, -4.05f, 0.4f, -5.5f, 1.5f)
                    curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
                    reflectiveCurveTo(2.11f, 4.65f, 1f, 5f)
                    verticalLineToRelative(14.65f)
                    curveToRelative(0f, 0.25f, 0.25f, 0.5f, 0.5f, 0.5f)
                    curveToRelative(0.1f, 0f, 0.15f, -0.05f, 0.25f, -0.05f)
                    curveTo(3.1f, 19.45f, 5.05f, 19f, 6.5f, 19f)
                    curveToRelative(1.95f, 0f, 4.05f, 0.4f, 5.5f, 1.5f)
                    curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                    curveToRelative(1.65f, 0f, 3.35f, 0.3f, 4.75f, 1.05f)
                    curveToRelative(0.1f, 0.05f, 0.15f, 0.05f, 0.25f, 0.05f)
                    curveToRelative(0.25f, 0f, 0.5f, -0.25f, 0.5f, -0.5f)
                    verticalLineTo(5f)
                    curveToRelative(-0.6f, -0.45f, -1.25f, -0.75f, -2f, -1f)
                    close()
                    moveTo(21f, 18.5f)
                    curveToRelative(-1.1f, -0.35f, -2.3f, -0.5f, -3.5f, -0.5f)
                    curveToRelative(-1.7f, 0f, -4.15f, 0.65f, -5.5f, 1.5f)
                    verticalLineTo(8f)
                    curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                    curveToRelative(1.2f, 0f, 2.4f, 0.15f, 3.5f, 0.5f)
                    verticalLineToRelative(11.5f)
                    close()
                }
            }.build()
    }

    val MenuBookOutlined: ImageVector by lazy {
        ImageVector
            .Builder(
                name = "MenuBookOutlined",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(21f, 5f)
                    curveToRelative(-1.11f, -0.35f, -2.33f, -0.5f, -3.5f, -0.5f)
                    curveToRelative(-1.95f, 0f, -4.05f, 0.4f, -5.5f, 1.5f)
                    curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
                    reflectiveCurveTo(2.11f, 4.65f, 1f, 5f)
                    verticalLineToRelative(14.65f)
                    curveToRelative(0f, 0.25f, 0.25f, 0.5f, 0.5f, 0.5f)
                    curveToRelative(0.1f, 0f, 0.15f, -0.05f, 0.25f, -0.05f)
                    curveTo(3.1f, 19.45f, 5.05f, 19f, 6.5f, 19f)
                    curveToRelative(1.95f, 0f, 4.05f, 0.4f, 5.5f, 1.5f)
                    curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                    curveToRelative(1.65f, 0f, 3.35f, 0.3f, 4.75f, 1.05f)
                    curveToRelative(0.1f, 0.05f, 0.15f, 0.05f, 0.25f, 0.05f)
                    curveToRelative(0.25f, 0f, 0.5f, -0.25f, 0.5f, -0.5f)
                    verticalLineTo(5f)
                    curveToRelative(-0.6f, -0.45f, -1.25f, -0.75f, -2f, -1f)
                    close()
                    moveTo(3f, 18.5f)
                    verticalLineTo(7f)
                    curveToRelative(1.1f, -0.35f, 2.3f, -0.5f, 3.5f, -0.5f)
                    curveToRelative(1.34f, 0f, 3.13f, 0.41f, 4.5f, 0.99f)
                    verticalLineToRelative(11.5f)
                    curveTo(9.63f, 18.41f, 7.84f, 18f, 6.5f, 18f)
                    curveToRelative(-1.2f, 0f, -2.4f, 0.15f, -3.5f, 0.5f)
                    close()
                    moveTo(13f, 18.49f)
                    verticalLineTo(7.49f)
                    curveToRelative(1.37f, -0.58f, 3.16f, -0.99f, 4.5f, -0.99f)
                    curveToRelative(1.2f, 0f, 2.4f, 0.15f, 3.5f, 0.5f)
                    verticalLineToRelative(11.5f)
                    curveToRelative(-1.1f, -0.35f, -2.3f, -0.5f, -3.5f, -0.5f)
                    curveToRelative(-1.34f, 0f, -3.13f, 0.41f, -4.5f, 0.99f)
                    close()
                }
            }.build()
    }

    val QuestionAnswerFilled: ImageVector by lazy {
        ImageVector
            .Builder(
                name = "QuestionAnswerFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(21f, 6f)
                    horizontalLineToRelative(-2f)
                    verticalLineToRelative(9f)
                    horizontalLineTo(6f)
                    verticalLineToRelative(2f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(11f)
                    lineToRelative(4f, 4f)
                    verticalLineTo(7f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    close()
                    moveTo(17f, 12f)
                    verticalLineTo(3f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    horizontalLineTo(3f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(14f)
                    lineToRelative(4f, -4f)
                    horizontalLineToRelative(10f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    close()
                }
            }.build()
    }

    val QuestionAnswerOutlined: ImageVector by lazy {
        ImageVector
            .Builder(
                name = "QuestionAnswerOutlined",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(15f, 4f)
                    verticalLineToRelative(7f)
                    horizontalLineTo(5.17f)
                    lineToRelative(-0.59f, 0.59f)
                    lineTo(4f, 12.17f)
                    verticalLineTo(4f)
                    horizontalLineToRelative(11f)
                    moveTo(16f, 2f)
                    horizontalLineTo(3f)
                    curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                    verticalLineToRelative(14f)
                    lineToRelative(4f, -4f)
                    horizontalLineToRelative(10f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                    verticalLineTo(3f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    close()
                    moveTo(21f, 6f)
                    horizontalLineToRelative(-2f)
                    verticalLineToRelative(9f)
                    horizontalLineTo(6f)
                    verticalLineToRelative(2f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(11f)
                    lineToRelative(4f, 4f)
                    verticalLineTo(7f)
                    curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                    close()
                }
            }.build()
    }

    val ErrorOutline: ImageVector by lazy {
        ImageVector
            .Builder(
                name = "ErrorOutline",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(11f, 15f)
                    horizontalLineToRelative(2f)
                    verticalLineToRelative(2f)
                    horizontalLineToRelative(-2f)
                    close()
                    moveTo(11f, 7f)
                    horizontalLineToRelative(2f)
                    verticalLineToRelative(6f)
                    horizontalLineToRelative(-2f)
                    close()
                    moveTo(11.99f, 2f)
                    curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
                    reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f)
                    curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                    reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                    close()
                    moveTo(12f, 20f)
                    curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f)
                    reflectiveCurveToRelative(3.58f, -8f, 8f, -8f)
                    reflectiveCurveToRelative(8f, 3.58f, 8f, 8f)
                    reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f)
                    close()
                }
            }.build()
    }

    val HomeOutlined: ImageVector by lazy {
        ImageVector
            .Builder(
                name = "HomeOutlined",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 5.69f)
                    lineToRelative(5f, 4.5f)
                    verticalLineTo(18f)
                    horizontalLineToRelative(-2f)
                    verticalLineToRelative(-6f)
                    horizontalLineTo(9f)
                    verticalLineToRelative(6f)
                    horizontalLineTo(7f)
                    verticalLineToRelative(-7.81f)
                    lineToRelative(5f, -4.5f)
                    moveTo(12f, 3f)
                    lineTo(2f, 12f)
                    horizontalLineToRelative(3f)
                    verticalLineToRelative(8f)
                    horizontalLineToRelative(6f)
                    verticalLineToRelative(-6f)
                    horizontalLineToRelative(2f)
                    verticalLineToRelative(6f)
                    horizontalLineToRelative(6f)
                    verticalLineToRelative(-8f)
                    horizontalLineToRelative(3f)
                    lineTo(12f, 3f)
                    close()
                }
            }.build()
    }
}

package com.islamsenegal.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamsenegal.platform.ThemeMode
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.opensans_bold
import com.islamsenegal.shared.opensans_medium
import com.islamsenegal.shared.opensans_regular
import com.islamsenegal.shared.opensans_semibold
import org.jetbrains.compose.resources.Font
import java.awt.ComponentOrientation
import java.text.Normalizer

internal data class DesktopExtendedColors(
    val goldAccent: Color,
    val cardBorder: Color,
    val hoverSurface: Color,
    val sidebarDivider: Color,
)

private val LightDesktopColors =
    DesktopExtendedColors(
        goldAccent = Color(0xFF8F6A40),
        cardBorder = Color(0xFFC5D8BF).copy(alpha = 0.65f),
        hoverSurface = Color(0xFFF0F5EC),
        sidebarDivider = Color(0xFFC5D8BF).copy(alpha = 0.7f),
    )

private val DarkDesktopColors =
    DesktopExtendedColors(
        goldAccent = Color(0xFFC49A6C),
        cardBorder = Color(0xFF3A5A3E).copy(alpha = 0.5f),
        hoverSurface = Color(0xFF213625),
        sidebarDivider = Color(0xFF3A5A3E).copy(alpha = 0.65f),
    )

internal val LocalDesktopColors = staticCompositionLocalOf { LightDesktopColors }

internal val desktopColors: DesktopExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalDesktopColors.current

// The desktop playlist uses the same sage palette and Open Sans as the mobile theme.
private val LightColors =
    lightColorScheme(
        primary = Color(0xFF3A6347),
        onPrimary = Color.White,
        secondaryContainer = Color(0xFFE8F0E4),
        onSecondaryContainer = Color(0xFF1E2D1F),
        background = Color(0xFFF4F8F0),
        onBackground = Color(0xFF1E2D1F),
        surface = Color(0xFFFFFFFE),
        onSurface = Color(0xFF1E2D1F),
        surfaceVariant = Color(0xFFE8F0E4),
        onSurfaceVariant = Color(0xFF5A6B5C),
        outline = Color(0xFF6E8571),
        outlineVariant = Color(0xFFC5D8BF),
        inverseSurface = Color(0xFF203124),
        inverseOnSurface = Color(0xFFF0F5EC),
        inversePrimary = Color(0xFF9AC9A8),
        error = Color(0xFFB3261E),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFF7BA889),
        onPrimary = Color(0xFF003720),
        secondaryContainer = Color(0xFF213B25),
        onSecondaryContainer = Color(0xFFE0E8E0),
        background = Color(0xFF0F1F12),
        onBackground = Color(0xFFE0E8E0),
        surface = Color(0xFF1A2C1E),
        onSurface = Color(0xFFE0E8E0),
        surfaceVariant = Color(0xFF213B25),
        onSurfaceVariant = Color(0xFFB0C5B5),
        outline = Color(0xFF789A7C),
        outlineVariant = Color(0xFF3A5A3E),
        inverseSurface = Color(0xFFE0E8E0),
        inverseOnSurface = Color(0xFF142417),
        inversePrimary = Color(0xFF3A6347),
        error = Color(0xFFFFB4AB),
    )

@Composable
internal fun DesktopTheme(
    settings: DesktopSettings,
    content: @Composable () -> Unit,
) {
    val fontFamily =
        FontFamily(
            Font(Res.font.opensans_regular, FontWeight.Normal),
            Font(Res.font.opensans_medium, FontWeight.Medium),
            Font(Res.font.opensans_semibold, FontWeight.SemiBold),
            Font(Res.font.opensans_bold, FontWeight.Bold),
        )
    val locale = settings.locale
    val dark =
        when (settings.appearance) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
        }
    val layoutDirection =
        if (ComponentOrientation.getOrientation(locale).isLeftToRight) {
            LayoutDirection.Ltr
        } else {
            LayoutDirection.Rtl
        }
    val textAlign = if (layoutDirection == LayoutDirection.Rtl) TextAlign.Right else TextAlign.Unspecified
    val typography = desktopTypography(fontFamily, textAlign)
    val textInputFocus = remember { TextInputFocusTracker() }
    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalDesktopLocale provides locale,
        LocalDesktopColors provides if (dark) DarkDesktopColors else LightDesktopColors,
        LocalTextInputFocus provides textInputFocus,
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = typography,
            content = content,
        )
    }
}

internal class TextInputFocusTracker {
    var activeFields by mutableIntStateOf(0)
        private set

    val isFocused: Boolean
        get() = activeFields > 0

    fun acquire() {
        activeFields++
    }

    fun release() {
        activeFields = (activeFields - 1).coerceAtLeast(0)
    }
}

internal val LocalTextInputFocus = compositionLocalOf { TextInputFocusTracker() }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DesktopTooltip(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    TooltipArea(
        tooltip = {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                border = BorderStroke(1.dp, desktopColors.cardBorder),
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
        delayMillis = 450,
        modifier = modifier,
        content = content,
    )
}

private val COMBINING_MARKS = Regex("\\p{M}+")

internal fun String.matchesFilter(query: String): Boolean {
    val normalizedQuery = query.trim().stripDiacritics()
    if (normalizedQuery.isEmpty()) return true
    return stripDiacritics().contains(normalizedQuery, ignoreCase = true)
}

private fun String.stripDiacritics(): String = Normalizer.normalize(this, Normalizer.Form.NFD).replace(COMBINING_MARKS, "")

private fun desktopTypography(
    fontFamily: FontFamily,
    textAlign: TextAlign,
): Typography {
    fun style(
        size: Int,
        lineHeight: Int,
        weight: FontWeight = FontWeight.Normal,
        letterSpacing: Float = 0f,
    ) = TextStyle(
        fontFamily = fontFamily,
        textDirection = TextDirection.ContentOrLtr,
        textAlign = textAlign,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        fontWeight = weight,
        letterSpacing = letterSpacing.sp,
    )
    return Typography(
        displayLarge = style(40, 48, FontWeight.Bold, -0.4f),
        displayMedium = style(34, 42, FontWeight.Bold, -0.3f),
        displaySmall = style(28, 36, FontWeight.Bold, -0.3f),
        headlineLarge = style(28, 36, FontWeight.Bold, -0.3f),
        headlineMedium = style(24, 32, FontWeight.Bold, -0.3f),
        headlineSmall = style(22, 28, FontWeight.SemiBold, -0.2f),
        titleLarge = style(19, 26, FontWeight.SemiBold, -0.2f),
        titleMedium = style(16, 22, FontWeight.SemiBold, -0.1f),
        titleSmall = style(15, 20, FontWeight.Medium, -0.1f),
        bodyLarge = style(16, 25, FontWeight.Normal, 0f),
        bodyMedium = style(14, 20, FontWeight.Normal, 0f),
        bodySmall = style(13, 18, FontWeight.Normal, 0f),
        labelLarge = style(14, 20, FontWeight.Medium, 0f),
        labelMedium = style(12, 16, FontWeight.Medium, 0.1f),
        labelSmall = style(11, 14, FontWeight.Medium, 0.1f),
    )
}

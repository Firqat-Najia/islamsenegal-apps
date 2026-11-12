package com.islamsenegal.ui.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.PrefsKeys
import com.islamsenegal.platform.ThemeMode
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.opensans_bold
import com.islamsenegal.shared.opensans_medium
import com.islamsenegal.shared.opensans_regular
import com.islamsenegal.shared.opensans_semibold
import org.jetbrains.compose.resources.Font

// Primary sage/olive green palette (matching reference Islamic app)
val GreenPrimary = Color(0xFF4E7C5B)
val GreenDark = Color(0xFF3A6347)
val GreenLight = Color(0xFF7BA889)
val GreenSurface = Color(0xFFE8F0E4)
val GreenMuted = Color(0xFFC5D8BF)

// Accent warm gold/amber
val GoldAccent = Color(0xFFC49A6C)
val GoldLight = Color(0xFFD4B08A)
val GoldDark = Color(0xFFA67B4B)

// Gold as a foreground on light surfaces (hearts, now playing): 4.2:1 or more on every light surface.
val GoldInk = Color(0xFF8F6A40)

// Backgrounds
val SageBackground = Color(0xFFF4F8F0)
val SageBackgroundLight = Color(0xFFF9FBF6)
val CardWhite = Color(0xFFFFFFFE)

// Text
val TextDark = Color(0xFF1E2D1F)
val TextMedium = Color(0xFF5A6B5C)
val SageMuted = Color(0xFF6E8571)

// Dark theme specific
val DarkSurface = Color(0xFF1A2C1E)
val DarkBackground = Color(0xFF0F1F12)
val DarkCard = Color(0xFF213B25)
val GreenPrimaryDark = Color(0xFF7BA889)

// Keep backward compat aliases used elsewhere
val TealPrimary = GreenPrimary
val TealDark = GreenDark
val TealLight = GreenLight
val TealSurface = GreenSurface
val TealMuted = GreenMuted
val OrangeAccent = GoldAccent
val OrangeLight = GoldLight
val OrangeDark = GoldDark
val MintBackground = SageBackground

data class AppExtendedColors(
    val gradientStart: Color,
    val gradientEnd: Color,
    val accentOrange: Color,
    val accentOrangeLight: Color,
    val cardBackground: Color,
    val textSecondary: Color,
    val iconMuted: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val tealSurface: Color,
    val tealMuted: Color,
)

val LightExtendedColors =
    AppExtendedColors(
        gradientStart = Color(0xFFEAF2E6),
        gradientEnd = Color(0xFFF6FAF3),
        accentOrange = GoldInk,
        accentOrangeLight = GoldLight,
        cardBackground = CardWhite,
        textSecondary = TextMedium,
        iconMuted = SageMuted,
        shimmerBase = GreenMuted.copy(alpha = 0.3f),
        shimmerHighlight = GreenMuted.copy(alpha = 0.1f),
        tealSurface = GreenSurface,
        tealMuted = GreenMuted,
    )

val DarkExtendedColors =
    AppExtendedColors(
        gradientStart = DarkBackground,
        gradientEnd = Color(0xFF152A18),
        accentOrange = GoldAccent,
        accentOrangeLight = GoldLight,
        cardBackground = DarkCard,
        textSecondary = Color(0xFFB0C5B5),
        iconMuted = Color(0xFF789A7C),
        shimmerBase = Color(0xFF2C4A30),
        shimmerHighlight = Color(0xFF1E3622),
        tealSurface = Color(0xFF1A2C1E),
        tealMuted = Color(0xFF254528),
    )

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme =
    lightColorScheme(
        primary = GreenPrimary,
        onPrimary = Color.White,
        primaryContainer = GreenLight,
        onPrimaryContainer = Color(0xFF002200),
        secondary = GoldAccent,
        onSecondary = TextDark,
        secondaryContainer = GoldLight.copy(alpha = 0.2f),
        background = SageBackground,
        onBackground = TextDark,
        surface = CardWhite,
        onSurface = TextDark,
        surfaceVariant = GreenSurface,
        onSurfaceVariant = TextMedium,
        outline = GreenMuted,
        error = Color(0xFFD32F2F),
        onError = Color.White,
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = GreenPrimaryDark,
        onPrimary = Color(0xFF003720),
        primaryContainer = GreenDark,
        onPrimaryContainer = GreenMuted,
        secondary = GoldAccent,
        onSecondary = TextDark,
        secondaryContainer = GoldDark.copy(alpha = 0.3f),
        background = DarkBackground,
        onBackground = Color(0xFFE0E8E0),
        surface = DarkSurface,
        onSurface = Color(0xFFE0E8E0),
        surfaceVariant = DarkCard,
        onSurfaceVariant = Color(0xFFB0C5B5),
        outline = Color(0xFF3A5A3E),
        error = Color(0xFFEF5350),
        onError = Color.White,
    )

@Composable
private fun openSansFamily(): FontFamily =
    FontFamily(
        Font(Res.font.opensans_regular, FontWeight.Normal),
        Font(Res.font.opensans_medium, FontWeight.Medium),
        Font(Res.font.opensans_semibold, FontWeight.SemiBold),
        Font(Res.font.opensans_bold, FontWeight.Bold),
    )

@Composable
private fun appTypography(): Typography {
    val fontFamily = openSansFamily()
    val textAlign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.Right else TextAlign.Unspecified
    return Typography(
        headlineLarge =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                lineHeight = 40.sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                lineHeight = 32.sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                lineHeight = 28.sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                lineHeight = 26.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.3).sp,
                lineHeight = 22.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.1).sp,
                lineHeight = 20.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.3).sp,
                lineHeight = 24.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.2).sp,
                lineHeight = 20.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp,
                lineHeight = 18.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.1).sp,
                lineHeight = 20.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.1.sp,
                lineHeight = 16.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = fontFamily,
                textDirection = TextDirection.ContentOrLtr,
                textAlign = textAlign,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.1.sp,
                lineHeight = 14.sp,
            ),
    )
}

class ThemeController(
    private val appPreferences: AppPreferences,
) {
    var mode by mutableStateOf(loadMode())
        private set

    fun selectMode(mode: ThemeMode) {
        appPreferences.putInt(PrefsKeys.THEME_MODE, mode.preferenceValue)
        this.mode = mode
    }

    private fun loadMode(): ThemeMode {
        val savedMode =
            if (appPreferences.contains(PrefsKeys.THEME_MODE)) {
                appPreferences.getInt(PrefsKeys.THEME_MODE, ThemeMode.SYSTEM.preferenceValue)
            } else {
                null
            }
        val legacyDarkMode =
            if (savedMode == null && appPreferences.contains(PrefsKeys.DARK_MODE)) {
                appPreferences.getBoolean(PrefsKeys.DARK_MODE, false)
            } else {
                null
            }
        return ThemeMode.fromPreferences(savedMode, legacyDarkMode)
    }
}

val LocalThemeController =
    staticCompositionLocalOf<ThemeController> {
        error("No ThemeController provided")
    }

@Composable
fun IslamSenegalTheme(
    themeController: ThemeController? = null,
    content: @Composable () -> Unit,
) {
    val mode = themeController?.mode ?: ThemeMode.SYSTEM
    val darkTheme =
        when (mode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
        }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val typography = appTypography()
    SystemBarsAppearance(mode, darkTheme)

    if (themeController != null) {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalExtendedColors provides extendedColors,
            LocalThemeController provides themeController,
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = typography,
                content = content,
            )
        }
    } else {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalExtendedColors provides extendedColors,
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = typography,
                content = content,
            )
        }
    }
}

object AppTheme {
    val extendedColors: AppExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalExtendedColors.current
}

fun backgroundGradient(isDark: Boolean): Brush {
    val colors = if (isDark) DarkExtendedColors else LightExtendedColors
    return Brush.verticalGradient(
        colors = listOf(colors.gradientStart, colors.gradientEnd),
    )
}

@Composable
fun appBackgroundGradient(): Brush {
    val ext = AppTheme.extendedColors
    return Brush.verticalGradient(
        colors = listOf(ext.gradientStart, ext.gradientEnd),
    )
}

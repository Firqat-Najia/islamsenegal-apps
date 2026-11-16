package com.islamsenegal.ui.screens.writtenfatawa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.islamsenegal.data.models.WrittenFatwaThemeCard
import com.islamsenegal.fatawa.ThemeIconKind

/** The editors' uploaded icon when there is one, otherwise an icon picked from the theme's name. */
@Composable
fun WrittenFatwaThemeIcon(
    theme: WrittenFatwaThemeCard,
    modifier: Modifier = Modifier,
) {
    var failed by remember(theme.iconUrl) { mutableStateOf(false) }
    val url = theme.iconUrl
    if (url != null && !failed) {
        // Uploaded icons are dark glyphs drawn for a light page: give them a light disc in dark mode.
        val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            onError = { failed = true },
            modifier =
                if (dark) {
                    modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.9f))
                        .padding(10.dp)
                } else {
                    modifier.size(32.dp)
                },
        )
    } else {
        Icon(
            imageVector = ThemeIconKind.forThemeName(theme.name).icon,
            contentDescription = null,
            modifier = modifier.size(28.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

private val ThemeIconKind.icon: ImageVector
    get() =
        when (this) {
            ThemeIconKind.Prayer -> Icons.Outlined.SelfImprovement
            ThemeIconKind.Fasting -> Icons.Outlined.NightsStay
            ThemeIconKind.Marriage -> Icons.Outlined.FavoriteBorder
            ThemeIconKind.Zakat -> Icons.Outlined.VolunteerActivism
            ThemeIconKind.Creed -> Icons.AutoMirrored.Outlined.MenuBook
            ThemeIconKind.Family -> Icons.Outlined.Groups
            ThemeIconKind.Commerce -> Icons.Outlined.Storefront
            ThemeIconKind.Purification -> Icons.Outlined.WaterDrop
            ThemeIconKind.Work -> Icons.Outlined.Work
            ThemeIconKind.Book -> Icons.Outlined.AutoStories
        }

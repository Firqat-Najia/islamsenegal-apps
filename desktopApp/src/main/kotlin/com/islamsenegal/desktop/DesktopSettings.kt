package com.islamsenegal.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.islamsenegal.desktop.resources.desktop_language
import com.islamsenegal.desktop.resources.desktop_shortcut_focus_player
import com.islamsenegal.desktop.resources.desktop_shortcut_play_pause
import com.islamsenegal.desktop.resources.desktop_shortcut_seek
import com.islamsenegal.desktop.resources.desktop_shortcuts
import com.islamsenegal.desktop.resources.desktop_website
import com.islamsenegal.platform.ThemeMode
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.about
import com.islamsenegal.shared.app_description
import com.islamsenegal.shared.appearance
import com.islamsenegal.shared.appearance_dark
import com.islamsenegal.shared.appearance_light
import com.islamsenegal.shared.appearance_system
import com.islamsenegal.shared.back
import com.islamsenegal.shared.settings
import com.islamsenegal.shared.version
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import java.util.Properties
import java.util.prefs.BackingStoreException
import java.util.prefs.Preferences
import com.islamsenegal.desktop.resources.Res as DesktopRes

internal enum class DesktopLanguage(
    val tag: String,
    val nameInLanguage: String,
) {
    System("", ""),
    French("fr", "Français"),
    English("en", "English"),
    Arabic("ar", "العربية"),
    Spanish("es", "Español"),
}

internal val LocalDesktopLocale = staticCompositionLocalOf { Locale.getDefault() }

internal class DesktopSettings(
    private val preferences: Preferences?,
) {
    private val systemLocale = Locale.getDefault()

    var appearance by mutableStateOf(
        ThemeMode.fromPreferences(preferences?.get("appearance", null)?.toIntOrNull(), null),
    )
        private set
    var language by mutableStateOf(
        DesktopLanguage.entries.firstOrNull { it.tag == preferences?.get("language", "") } ?: DesktopLanguage.System,
    )
        private set

    val locale: Locale
        get() = if (language == DesktopLanguage.System) systemLocale else Locale.forLanguageTag(language.tag)

    init {
        Locale.setDefault(locale)
    }

    fun chooseAppearance(value: ThemeMode) {
        appearance = value
        save("appearance", value.preferenceValue.toString())
    }

    fun chooseLanguage(value: DesktopLanguage) {
        language = value
        Locale.setDefault(locale)
        save("language", value.tag)
    }

    private fun save(
        key: String,
        value: String,
    ) {
        try {
            preferences?.put(key, value)
            preferences?.flush()
        } catch (_: BackingStoreException) {
            // The chosen setting remains active for the session.
        } catch (_: SecurityException) {
            // The chosen setting remains active for the session.
        }
    }
}

@Composable
internal fun DesktopSettingsScreen(settings: DesktopSettings) {
    val system = stringResource(Res.string.appearance_system)
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val uriHandler = LocalUriHandler.current

    fun languageName(language: DesktopLanguage) = if (language == DesktopLanguage.System) system else language.nameInLanguage
    val appearances =
        mapOf(
            ThemeMode.SYSTEM to system,
            ThemeMode.LIGHT to stringResource(Res.string.appearance_light),
            ThemeMode.DARK to stringResource(Res.string.appearance_dark),
        )
    val shortcuts =
        listOf(
            stringResource(DesktopRes.string.desktop_shortcut_play_pause) to "Space",
            stringResource(DesktopRes.string.desktop_shortcut_seek) to "Alt + ← / →",
            stringResource(DesktopRes.string.desktop_shortcut_focus_player) to "F6",
            stringResource(Res.string.back) to "Esc",
        )
    DesktopList(maxWidth = 740) {
        item {
            Box(Modifier.padding(bottom = 6.dp)) {
                DesktopHeading(stringResource(Res.string.settings))
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, extended.cardBorder),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    SettingChoiceRow(
                        label = stringResource(DesktopRes.string.desktop_language),
                        selected = languageName(settings.language),
                        options = DesktopLanguage.entries.map { languageName(it) to { settings.chooseLanguage(it) } },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        color = extended.cardBorder,
                    )
                    SettingChoiceRow(
                        label = stringResource(Res.string.appearance),
                        selected = appearances.getValue(settings.appearance),
                        options = appearances.map { (mode, name) -> name to { settings.chooseAppearance(mode) } },
                    )
                }
            }
        }
        item {
            Box(Modifier.padding(top = 12.dp, bottom = 2.dp)) {
                DesktopHeading(stringResource(DesktopRes.string.desktop_shortcuts), small = true)
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, extended.cardBorder),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    shortcuts.forEachIndexed { index, (action, keycap) ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                color = extended.cardBorder,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = action,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(1.dp, extended.cardBorder),
                                ) {
                                    Text(
                                        text = keycap,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Box(Modifier.padding(top = 12.dp, bottom = 2.dp)) {
                DesktopHeading(stringResource(Res.string.about), small = true)
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, extended.cardBorder),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.app_description),
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    HorizontalDivider(color = extended.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        var linkFocused by remember { mutableStateOf(false) }
                        Surface(
                            onClick = { runCatching { uriHandler.openUri("https://islamsenegal.com") } },
                            modifier =
                                Modifier
                                    .onFocusChanged { linkFocused = it.isFocused }
                                    .pointerHoverIcon(PointerIcon.Hand),
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Transparent,
                            border = BorderStroke(if (linkFocused) 2.dp else 0.dp, if (linkFocused) colors.primary else Color.Transparent),
                        ) {
                            Text(
                                text = "${stringResource(DesktopRes.string.desktop_website)} · islamsenegal.com",
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                            )
                        }
                        Text(
                            text = stringResource(Res.string.version, DesktopVersion),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private val DesktopVersion =
    Properties()
        .apply {
            requireNotNull(DesktopSettings::class.java.getResourceAsStream("/desktop.properties")).use { load(it) }
        }.getProperty("version")

@Composable
private fun SettingChoiceRow(
    label: String,
    selected: String,
    options: List<Pair<String, () -> Unit>>,
) {
    var expanded by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val selector: @Composable (Modifier) -> Unit = { selectorModifier ->
        Box(selectorModifier) {
            Surface(
                onClick = { expanded = true },
                modifier =
                    Modifier
                        .heightIn(min = 36.dp)
                        .onFocusChanged { focused = it.isFocused }
                        .pointerHoverIcon(PointerIcon.Hand),
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) colors.primary else extended.cardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selected,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = colors.surface,
                border = BorderStroke(1.dp, extended.cardBorder),
            ) {
                options.forEach { (text, action) ->
                    val active = selected == text
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = text,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        trailingIcon =
                            if (active) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                null
                            },
                        onClick = {
                            expanded = false
                            action()
                        },
                        modifier = Modifier.semantics { this.selected = active },
                    )
                }
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
        if (maxWidth >= 420.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                selector(Modifier.widthIn(max = 260.dp))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = label,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                selector(Modifier)
            }
        }
    }
}

@Composable
internal fun DesktopSegmentedRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, desktopColors.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
internal fun SectionChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(9.dp)
    val background =
        when {
            selected -> colors.primary
            hovered -> colors.onSurface.copy(alpha = 0.06f)
            else -> Color.Transparent
        }
    val contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant
    Box(
        modifier =
            Modifier
                .heightIn(min = 36.dp)
                .clip(shape)
                .background(background)
                .border(if (focused) 2.dp else 0.dp, if (focused) colors.primary else Color.Transparent, shape)
                .hoverable(interactionSource)
                .pointerHoverIcon(PointerIcon.Hand)
                .onFocusChanged { focused = it.isFocused }
                .semantics { this.selected = selected }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
        )
    }
}

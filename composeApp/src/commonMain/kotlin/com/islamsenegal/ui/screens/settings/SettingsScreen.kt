package com.islamsenegal.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.islamsenegal.platform.ShareHandler
import com.islamsenegal.platform.StoreReview
import com.islamsenegal.platform.ThemeMode
import com.islamsenegal.player.AudioQuality
import com.islamsenegal.player.AudioQualitySettings
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.about
import com.islamsenegal.shared.appearance
import com.islamsenegal.shared.appearance_dark
import com.islamsenegal.shared.appearance_light
import com.islamsenegal.shared.appearance_system
import com.islamsenegal.shared.audio_quality
import com.islamsenegal.shared.audio_quality_high
import com.islamsenegal.shared.audio_quality_hint
import com.islamsenegal.shared.audio_quality_standard
import com.islamsenegal.shared.back
import com.islamsenegal.shared.close
import com.islamsenegal.shared.rate_app
import com.islamsenegal.shared.settings
import com.islamsenegal.shared.share_app
import com.islamsenegal.shared.share_app_message
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.app.LocalThemeController
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.contentWidth
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAboutClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val themeController = LocalThemeController.current
    val themeMode = themeController.mode
    var showAppearanceDialog by remember { mutableStateOf(false) }
    val shareHandler: ShareHandler = koinInject()
    val storeReview: StoreReview = koinInject()
    val shareAppTitle = stringResource(Res.string.share_app)
    val shareAppMessage = stringResource(Res.string.share_app_message)
    val qualitySettings: AudioQualitySettings = koinInject()
    val quality by qualitySettings.quality.collectAsState()
    var showQualityDialog by remember { mutableStateOf(false) }
    val standardQualityLabel = stringResource(Res.string.audio_quality_standard)
    val highQualityLabel = stringResource(Res.string.audio_quality_high)

    if (showAppearanceDialog) {
        AlertDialog(
            onDismissRequest = { showAppearanceDialog = false },
            title = { Text(stringResource(Res.string.appearance)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                    ThemeMode.entries.forEach { option ->
                        SettingsChoiceRow(
                            label = appearanceLabel(option),
                            selected = themeMode == option,
                            onClick = {
                                themeController.selectMode(option)
                                showAppearanceDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppearanceDialog = false }) { Text(stringResource(Res.string.close)) }
            },
        )
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text(stringResource(Res.string.audio_quality)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                    Text(stringResource(Res.string.audio_quality_hint), modifier = Modifier.padding(bottom = 12.dp))
                    AudioQuality.entries.forEach { option ->
                        SettingsChoiceRow(
                            label = if (option == AudioQuality.STANDARD) standardQualityLabel else highQualityLabel,
                            selected = quality == option,
                            onClick = {
                                qualitySettings.setQuality(option)
                                showQualityDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) { Text(stringResource(Res.string.close)) }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(Res.string.settings),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.back),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier,
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(brush = appBackgroundGradient())
                    .padding(padding),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .contentWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        SettingsNavRow(
                            icon = Icons.Default.DarkMode,
                            label = stringResource(Res.string.appearance),
                            supportingText = appearanceLabel(themeMode),
                            onClick = { showAppearanceDialog = true },
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 52.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        )

                        SettingsNavRow(
                            icon = Icons.Default.GraphicEq,
                            label = stringResource(Res.string.audio_quality),
                            supportingText = if (quality == AudioQuality.STANDARD) standardQualityLabel else highQualityLabel,
                            onClick = { showQualityDialog = true },
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 52.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        )

                        // About
                        SettingsNavRow(
                            icon = Icons.Default.Info,
                            label = stringResource(Res.string.about),
                            onClick = onAboutClick,
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 52.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        )

                        // Share app
                        SettingsNavRow(
                            icon = Icons.Default.Share,
                            label = shareAppTitle,
                            onClick = { shareHandler.share(shareAppTitle, shareAppMessage) },
                            showArrow = false,
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 52.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        )

                        SettingsNavRow(
                            icon = Icons.Default.Star,
                            label = stringResource(Res.string.rate_app),
                            onClick = storeReview::openStorePage,
                            showArrow = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun appearanceLabel(mode: ThemeMode): String =
    stringResource(
        when (mode) {
            ThemeMode.SYSTEM -> Res.string.appearance_system
            ThemeMode.DARK -> Res.string.appearance_dark
            ThemeMode.LIGHT -> Res.string.appearance_light
        },
    )

@Composable
private fun SettingsChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Text(label)
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    showArrow: Boolean = true,
    supportingText: String? = null,
) {
    val extended = AppTheme.extendedColors

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = extended.textSecondary,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            supportingText?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = extended.textSecondary) }
        }
        if (showArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = extended.iconMuted,
            )
        }
    }
}

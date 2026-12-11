package com.islamsenegal.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.islamsenegal.db.ListeningHistory
import com.islamsenegal.history.isCompleted
import com.islamsenegal.history.resumeProgress
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.history_minutes_left
import com.islamsenegal.shared.track_finished
import com.islamsenegal.shared.track_started
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DesktopListeningStatus(entry: ListeningHistory) {
    val progress = entry.resumeProgress()
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (progress != null) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.width(28.dp).height(3.dp).clearAndSetSemantics {},
                    color = colors.primary,
                    trackColor = colors.outlineVariant,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        } else if (entry.isCompleted) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.onSurfaceVariant)
        }
        Text(
            text =
                if (progress == null) {
                    stringResource(if (entry.isCompleted) Res.string.track_finished else Res.string.track_started)
                } else {
                    val minutes = progress.minutesLeft
                    pluralStringResource(Res.plurals.history_minutes_left, minutes, localizedDigits(minutes.toString()))
                },
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
    }
}

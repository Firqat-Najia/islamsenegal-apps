package com.islamsenegal.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.db.ListeningHistory
import com.islamsenegal.history.isCompleted
import com.islamsenegal.history.listeningHistoryEntry
import com.islamsenegal.history.resumeProgress
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.favorites
import com.islamsenegal.shared.history_minutes_left
import com.islamsenegal.shared.now_playing
import com.islamsenegal.shared.track_finished
import com.islamsenegal.shared.track_started
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.util.formatDuration
import com.islamsenegal.ui.util.localizedDigits
import com.islamsenegal.ui.util.localizedNumber
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TrackListItem(
    track: AudioTrack,
    isCurrentlyPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    isFavorite: Boolean = false,
    onFavoriteClick: () -> Unit = {},
    downloadState: DownloadState = DownloadState.Idle,
    onDownloadClick: () -> Unit = {},
    onDeleteDownloadClick: () -> Unit = {},
    offline: Boolean = false,
) {
    val extended = AppTheme.extendedColors

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 5.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(enabled = !offline || downloadState is DownloadState.Completed, onClick = onClick)
                .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Rounded square avatar
        AsyncImage(
            model = track.imageUrl ?: track.author?.photo,
            contentDescription = null,
            modifier =
                Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop,
        )

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title ?: "",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCurrentlyPlaying) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color =
                    if (isCurrentlyPlaying) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
            )

            // Author then duration; only the author is shortened, so the duration stays readable.
            val author = track.authorDisplayName
            val duration = track.duration?.takeIf { it > 0 }?.let { localizedDigits(formatDuration(it.toLong())) }
            if (author != null || duration != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    author?.let {
                        Text(
                            text = it,
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = extended.textSecondary,
                            fontSize = 12.sp,
                        )
                    }
                    // Separate texts, so the row, not the digits, decides the order in right-to-left layouts.
                    listOfNotNull("·".takeIf { author != null && duration != null }, duration).forEach {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            color = extended.textSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            val history = if (isPlaying) null else listeningHistoryEntry(track.id)
            if (isCurrentlyPlaying && history == null) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EqualizerAnimation(
                        isPlaying = isPlaying,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.now_playing),
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.accentOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            } else {
                history?.let { TrackListeningStatus(it) }
            }
        }

        // Favorite button
        IconButton(
            onClick = onFavoriteClick,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(Res.string.favorites),
                modifier = Modifier.size(20.dp),
                tint = if (isFavorite) extended.accentOrange else extended.iconMuted,
            )
        }

        // Download button
        if (offline && downloadState !is DownloadState.Completed) {
            Spacer(Modifier.size(36.dp))
        } else {
            DownloadButton(
                downloadState = downloadState,
                onDownloadClick = onDownloadClick,
                onDeleteClick = onDeleteDownloadClick,
            )
        }
    }
}

@Composable
internal fun TrackListeningStatus(
    entry: ListeningHistory,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    progressColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val progress = entry.resumeProgress()
    val finished = progress == null && entry.isCompleted
    val finishedLabel = if (finished) stringResource(Res.string.track_finished) else null
    Row(
        modifier = Modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (progress != null || finished) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                LinearProgressIndicator(
                    progress = { progress?.fraction ?: 1f },
                    modifier =
                        Modifier.width(36.dp).height(4.dp).clearAndSetSemantics {
                            if (finishedLabel != null) stateDescription = finishedLabel
                        },
                    color = progressColor,
                    trackColor = trackColor,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }
        if (!finished) {
            Text(
                text =
                    if (progress == null) {
                        stringResource(Res.string.track_started)
                    } else {
                        pluralStringResource(Res.plurals.history_minutes_left, progress.minutesLeft, localizedNumber(progress.minutesLeft))
                    },
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
            )
        }
    }
}

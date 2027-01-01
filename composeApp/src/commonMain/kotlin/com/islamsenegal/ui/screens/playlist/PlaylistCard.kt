package com.islamsenegal.ui.screens.playlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.islamsenegal.data.models.PlaylistSummary
import com.islamsenegal.data.models.webAddress
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.app_name
import com.islamsenegal.shared.tracks_count
import com.islamsenegal.ui.util.formatDuration
import com.islamsenegal.ui.util.localizedDigits
import com.islamsenegal.ui.util.localizedNumber
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PlaylistCard(
    playlist: PlaylistSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    Card(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        PlaylistArtwork(playlist.coverUrl, Modifier.fillMaxWidth().height(120.dp))
        Column(Modifier.padding(12.dp)) {
            Text(
                text = playlist.title,
                style = MaterialTheme.typography.titleSmall,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = playlistMeta(playlist.trackCount, playlist.durationMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Playlist artwork with the branded placeholder underneath, shown when the cover is missing or loading. */
@Composable
internal fun PlaylistArtwork(
    coverUrl: String?,
    modifier: Modifier = Modifier,
) {
    val cover = webAddress(coverUrl)
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.app_name),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(12.dp),
        )
        if (cover != null) {
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
internal fun playlistMeta(
    trackCount: Int,
    durationMs: Long?,
): String {
    val count = pluralStringResource(Res.plurals.tracks_count, trackCount, localizedNumber(trackCount))
    val duration = durationMs?.let { localizedDigits(formatDuration(it)) }
    return if (duration == null) count else "$count · $duration"
}

package com.islamsenegal.ui.screens.playlist

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.PlayablePlaylist
import com.islamsenegal.data.models.webAddress
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.add_to_favorites
import com.islamsenegal.shared.pause
import com.islamsenegal.shared.playlist_continue
import com.islamsenegal.shared.playlist_listen
import com.islamsenegal.shared.playlist_show_less
import com.islamsenegal.shared.playlist_show_more
import com.islamsenegal.shared.remove_from_favorites
import com.islamsenegal.shared.share
import com.islamsenegal.ui.app.AppTheme
import org.jetbrains.compose.resources.stringResource

private const val COLLAPSED_DESCRIPTION_LINES = 3

@Composable
internal fun PlaylistHeader(
    playlist: PlayablePlaylist,
    isFavorite: Boolean,
    onListen: () -> Unit,
    isPlaying: Boolean,
    continuation: AudioTrack?,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    canListen: Boolean = true,
) {
    val background = MaterialTheme.colorScheme.background
    val cover = webAddress(playlist.coverUrl)
    Box {
        if (cover != null) {
            // The cover, blurred, tinted and faded out at the bottom, sets the tone behind the header.
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.3f), 0.2f to Color.Black, 1f to Color.Transparent),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize().blur(32.dp),
                )
                Box(Modifier.matchParentSize().background(background.copy(alpha = 0.55f)))
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PlaylistArtwork(
                playlist.coverUrl,
                Modifier
                    .widthIn(max = 216.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .shadow(12.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp)),
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = playlist.title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = playlistMeta(playlist.trackCount, playlist.durationMs),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = AppTheme.extendedColors.textSecondary,
            )
            Spacer(Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onListen,
                    enabled = canListen,
                    modifier = Modifier.weight(1f, fill = false).widthIn(min = 160.dp).heightIn(min = 52.dp),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(
                        stringResource(
                            when {
                                isPlaying -> Res.string.pause
                                continuation != null -> Res.string.playlist_continue
                                else -> Res.string.playlist_listen
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                FilledTonalIconButton(onClick = onFavorite, modifier = Modifier.size(52.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription =
                            stringResource(if (isFavorite) Res.string.remove_from_favorites else Res.string.add_to_favorites),
                        tint = if (isFavorite) AppTheme.extendedColors.accentOrange else LocalContentColor.current,
                    )
                }
                FilledTonalIconButton(onClick = onShare, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Filled.Share, contentDescription = stringResource(Res.string.share))
                }
            }
            continuation?.title?.takeIf { it.isNotBlank() }?.let { title ->
                Text(
                    text = title,
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            playlist.description?.let { PlaylistDescription(it) }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PlaylistDescription(text: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var overflows by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            // Catalogue text follows its own language: a French description stays left-aligned in the Arabic UI.
            textAlign = TextAlign.Start,
            maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_DESCRIPTION_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
            modifier = Modifier.fillMaxWidth().animateContentSize(),
        )
        if (overflows || expanded) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(stringResource(if (expanded) Res.string.playlist_show_less else Res.string.playlist_show_more))
            }
        }
    }
}

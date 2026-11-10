package com.islamsenegal.ui.screens.collection

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.islamsenegal.data.models.PlayablePlaylist
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.collection_label
import com.islamsenegal.shared.collection_listen
import com.islamsenegal.shared.collection_show_less
import com.islamsenegal.shared.collection_show_more
import com.islamsenegal.ui.app.AppTheme
import org.jetbrains.compose.resources.stringResource

private const val COLLAPSED_DESCRIPTION_LINES = 3

@Composable
internal fun CollectionHeader(
    collection: PlayablePlaylist,
    onListen: () -> Unit,
) {
    val background = MaterialTheme.colorScheme.background
    Box {
        if (collection.coverUrl != null) {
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
                    model = collection.coverUrl,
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
            CollectionArtwork(
                collection.coverUrl,
                Modifier
                    .fillMaxWidth(0.6f)
                    .widthIn(max = 280.dp)
                    .aspectRatio(1f)
                    .shadow(12.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp)),
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = collection.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text =
                    stringResource(Res.string.collection_label) + " · " +
                        collectionMeta(collection.trackCount, collection.durationMs),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = AppTheme.extendedColors.textSecondary,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onListen,
                modifier = Modifier.widthIn(min = 200.dp).height(52.dp),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(Res.string.collection_listen), style = MaterialTheme.typography.titleMedium)
            }
            collection.description?.let { CollectionDescription(it) }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CollectionDescription(text: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var overflows by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_DESCRIPTION_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
            modifier = Modifier.fillMaxWidth().animateContentSize(),
        )
        if (overflows || expanded) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(stringResource(if (expanded) Res.string.collection_show_less else Res.string.collection_show_more))
            }
        }
    }
}

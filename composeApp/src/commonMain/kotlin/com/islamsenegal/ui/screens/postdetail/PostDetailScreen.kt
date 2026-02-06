package com.islamsenegal.ui.screens.postdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.add_favorite_success
import com.islamsenegal.shared.by_author
import com.islamsenegal.shared.play
import com.islamsenegal.shared.remove_favorite
import com.islamsenegal.shared.share
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    onBack: () -> Unit,
    viewModel: PostDetailViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val isFavorite by viewModel.isFavorite.collectAsState()
    val track = uiState.track

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = track?.title ?: "",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("\u2190", fontSize = 20.sp)
                    }
                },
                actions = {
                    // Favorite toggle
                    IconButton(onClick = { viewModel.toggleFavorite() }) {
                        Text(
                            text = if (isFavorite) "\u2665" else "\u2661",
                            fontSize = 22.sp,
                            color = if (isFavorite) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    // Share
                    IconButton(onClick = { /* Share via ShareHandler */ }) {
                        Text("\u2B06", fontSize = 20.sp)
                    }
                }
            )
        },
        modifier = modifier
    ) { padding ->
        if (track == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(Res.string.play))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header image
                AsyncImage(
                    model = track.imageUrl ?: track.author?.photo,
                    contentDescription = track.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)),
                    contentScale = ContentScale.Crop
                )

                Spacer(Modifier.height(16.dp))

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    // Title
                    Text(
                        text = track.title ?: "",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.height(8.dp))

                    // Author
                    track.author?.fullname?.let { author ->
                        Text(
                            text = "${stringResource(Res.string.by_author)} $author",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Play button
                    Row {
                        Button(
                            onClick = { viewModel.playTrack() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("\u25B6 ${stringResource(Res.string.play)}")
                        }

                        Spacer(Modifier.width(8.dp))

                        OutlinedButton(
                            onClick = { viewModel.toggleFavorite() }
                        ) {
                            Text(
                                if (isFavorite) {
                                    stringResource(Res.string.remove_favorite)
                                } else {
                                    stringResource(Res.string.add_favorite_success)
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Description
                    track.description?.let { description ->
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

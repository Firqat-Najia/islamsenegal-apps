package com.islamsenegal.ui.screens.sourate

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cash.paging.compose.collectAsLazyPagingItems
import com.islamsenegal.data.models.Track
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourateListScreen(
    playlistTitle: String,
    onBack: () -> Unit,
    viewModel: SourateListViewModel,
    modifier: Modifier = Modifier
) {
    val pagingItems = viewModel.tracks.collectAsLazyPagingItems()
    val loadState = pagingItems.loadState

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = playlistTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("\u2190", fontSize = 20.sp)
                    }
                }
            )
        },
        modifier = modifier
    ) { padding ->
        when {
            loadState.refresh is androidx.paging.LoadState.Loading && pagingItems.itemCount == 0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding)
                ) {
                    items(8) { ShimmerTrackItem() }
                }
            }

            loadState.refresh is androidx.paging.LoadState.Error && pagingItems.itemCount == 0 -> {
                val error = (loadState.refresh as androidx.paging.LoadState.Error).error
                ErrorView(
                    message = error.message,
                    onRetry = { pagingItems.retry() },
                    modifier = Modifier.padding(padding)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding)
                ) {
                    items(
                        count = pagingItems.itemCount,
                        key = { index -> pagingItems[index]?.id ?: index }
                    ) { index ->
                        val track = pagingItems[index]
                        track?.let {
                            SourateItem(
                                track = it,
                                index = index + 1,
                                onClick = { viewModel.onTrackClicked(it, null) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourateItem(
    track: Track,
    index: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Number badge
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .then(Modifier),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$index",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title ?: "",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            track.durationRendered?.let { duration ->
                Text(
                    text = duration,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }
    }
}

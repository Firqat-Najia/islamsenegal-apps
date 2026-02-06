package com.islamsenegal.ui.screens.postlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cash.paging.compose.LazyPagingItems
import app.cash.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.TrackListItem
import com.islamsenegal.ui.components.shimmer.ShimmerHeaderItem
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostListScreen(
    modifier: Modifier = Modifier,
    viewModel: PostListViewModel = koinViewModel(),
    playerController: AudioPlayerController = koinInject()
) {
    val pagingItems: LazyPagingItems<AudioTrack> = viewModel.tracks.collectAsLazyPagingItems()
    val listState = rememberLazyListState()

    val loadState = pagingItems.loadState
    val isRefreshing = loadState.refresh is androidx.paging.LoadState.Loading && pagingItems.itemCount > 0

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { pagingItems.refresh() },
        modifier = modifier.fillMaxSize()
    ) {
        when {
            loadState.refresh is androidx.paging.LoadState.Loading && pagingItems.itemCount == 0 -> {
                // Shimmer loading
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item { ShimmerHeaderItem() }
                    items(6) { ShimmerTrackItem() }
                }
            }

            loadState.refresh is androidx.paging.LoadState.Error && pagingItems.itemCount == 0 -> {
                val error = (loadState.refresh as androidx.paging.LoadState.Error).error
                ErrorView(
                    message = error.message,
                    onRetry = { pagingItems.retry() }
                )
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Header item (first track as featured)
                    if (pagingItems.itemCount > 0) {
                        item(key = "header") {
                            val firstTrack = pagingItems[0]
                            firstTrack?.let {
                                FeaturedHeaderItem(
                                    track = it,
                                    onClick = {
                                        val allTracks = (0 until pagingItems.itemCount)
                                            .mapNotNull { i -> pagingItems[i] }
                                        viewModel.onTrackClicked(it, allTracks, 0)
                                    }
                                )
                            }
                        }
                    }

                    // Track items (starting from index 1)
                    val startIndex = if (pagingItems.itemCount > 0) 1 else 0
                    items(
                        count = (pagingItems.itemCount - startIndex).coerceAtLeast(0),
                        key = { index -> pagingItems[index + startIndex]?.id ?: index }
                    ) { index ->
                        val actualIndex = index + startIndex
                        val track = pagingItems[actualIndex]
                        track?.let {
                            TrackListItem(
                                track = it,
                                playerController = playerController,
                                onClick = {
                                    val allTracks = (0 until pagingItems.itemCount)
                                        .mapNotNull { i -> pagingItems[i] }
                                    viewModel.onTrackClicked(it, allTracks, actualIndex)
                                }
                            )
                        }
                    }

                    // Loading more indicator
                    if (loadState.append is androidx.paging.LoadState.Loading) {
                        items(3) { ShimmerTrackItem() }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedHeaderItem(
    track: AudioTrack,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(16.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(Modifier.let {
                it
            })
    ) {
        AsyncImage(
            model = track.imageUrl ?: track.author?.photo,
            contentDescription = track.title,
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Text(
                text = track.title ?: "",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

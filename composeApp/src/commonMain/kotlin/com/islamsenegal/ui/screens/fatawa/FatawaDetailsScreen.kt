package com.islamsenegal.ui.screens.fatawa

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import app.cash.paging.compose.collectAsLazyPagingItems
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.TrackListItem
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FatawaDetailsScreen(
    categoryName: String,
    onBack: () -> Unit,
    viewModel: FatawaDetailsViewModel,
    modifier: Modifier = Modifier,
    playerController: AudioPlayerController = koinInject()
) {
    val pagingItems = viewModel.tracks.collectAsLazyPagingItems()
    val loadState = pagingItems.loadState

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = categoryName,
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
                            TrackListItem(
                                track = it,
                                playerController = playerController,
                                onClick = { viewModel.onTrackClicked(it) }
                            )
                        }
                    }

                    if (loadState.append is androidx.paging.LoadState.Loading) {
                        items(3) { ShimmerTrackItem() }
                    }
                }
            }
        }
    }
}

package com.islamsenegal.ui.screens.quran

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paging.compose.collectAsLazyPagingItems
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.PlaylistGridItem
import com.islamsenegal.ui.components.shimmer.ShimmerGridItem
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun QuranListScreen(
    onPlaylistClick: (playlistId: Int, playlistTitle: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuranListViewModel = koinViewModel()
) {
    val pagingItems = viewModel.quranReciters.collectAsLazyPagingItems()
    val loadState = pagingItems.loadState

    when {
        loadState.refresh is androidx.paging.LoadState.Loading && pagingItems.itemCount == 0 -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = modifier.fillMaxSize()
            ) {
                items(6) { ShimmerGridItem() }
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
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = modifier.fillMaxSize()
            ) {
                items(
                    count = pagingItems.itemCount,
                    key = { index -> pagingItems[index]?.id ?: index }
                ) { index ->
                    val playlist = pagingItems[index]
                    playlist?.let {
                        PlaylistGridItem(
                            playlist = it,
                            onClick = {
                                onPlaylistClick(
                                    it.id ?: 0,
                                    it.title ?: it.name ?: ""
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

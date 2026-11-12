package com.islamsenegal.ui.screens.quran

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.cash.paging.compose.collectAsLazyPagingItems
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.discover_reciters
import com.islamsenegal.shared.quran_choose
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.ListDetail
import com.islamsenegal.ui.components.common.ListDetailPane
import com.islamsenegal.ui.components.common.PlaylistGridItem
import com.islamsenegal.ui.components.common.RefreshContent
import com.islamsenegal.ui.components.shimmer.ShimmerGridItem
import com.islamsenegal.ui.screens.sourate.SourateListContent
import com.islamsenegal.ui.screens.sourate.SourateListViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun QuranListScreen(
    onPlaylistClick: (playlistId: Int, playlistTitle: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuranListViewModel = koinViewModel(),
) {
    // The reciter shown beside the list on wide windows: playlist id and title.
    var selected by rememberSaveable { mutableStateOf<Pair<Int, String>?>(null) }
    ListDetail(
        selected = selected,
        onSelectedChange = { selected = it },
        onOpen = { (id, title) -> onPlaylistClick(id, title) },
        empty = { ErrorView(message = Res.string.quran_choose, icon = Icons.Outlined.LibraryMusic) },
        modifier = modifier.fillMaxSize(),
        list = { listModifier, onItemClick -> QuranReciterList(viewModel, selected?.first, onItemClick, listModifier) },
        detail = { (id, title) ->
            val reciter: SourateListViewModel = koinViewModel(key = "sourate-$id") { parametersOf(id) }
            ListDetailPane(title) { SourateListContent(title, reciter, Modifier.fillMaxSize()) }
        },
    )
}

@Composable
private fun QuranReciterList(
    viewModel: QuranListViewModel,
    selectedId: Int?,
    onItemClick: (Pair<Int, String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagingItems = viewModel.quranReciters.collectAsLazyPagingItems()
    val loadState = pagingItems.loadState

    Column(modifier = modifier) {
        // Section header
        Text(
            text = stringResource(Res.string.discover_reciters),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )

        RefreshContent(
            pagingItems = pagingItems,
        ) {
            when {
                loadState.refresh is androidx.paging.LoadState.Loading && pagingItems.itemCount == 0 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(140.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(6) { ShimmerGridItem() }
                    }
                }

                loadState.refresh is androidx.paging.LoadState.Error && pagingItems.itemCount == 0 -> {
                    val error = (loadState.refresh as androidx.paging.LoadState.Error).error
                    ErrorView(
                        error = error,
                        onRetry = { pagingItems.retry() },
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(140.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            count = pagingItems.itemCount,
                            key = { index -> index },
                        ) { index ->
                            val playlist = pagingItems[index]
                            playlist?.let {
                                PlaylistGridItem(
                                    playlist = it,
                                    onClick = { onItemClick((it.id ?: 0) to (it.title ?: it.name ?: "")) },
                                    selected = it.id != null && it.id == selectedId,
                                )
                            }
                        }

                        // Loading more indicator
                        if (loadState.append is androidx.paging.LoadState.Loading) {
                            items(4) { ShimmerGridItem() }
                        }
                    }
                }
            }
        }
    }
}

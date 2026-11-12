package com.islamsenegal.ui.screens.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import app.cash.paging.compose.collectAsLazyPagingItems
import app.cash.paging.compose.itemKey
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.playlist_choose
import com.islamsenegal.shared.playlist_clear_search
import com.islamsenegal.shared.playlist_empty
import com.islamsenegal.shared.playlist_label
import com.islamsenegal.shared.playlist_search_hint
import com.islamsenegal.shared.retry_text
import com.islamsenegal.shared.search_no_results
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.shimmer.ShimmerGridItem
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

// Wide enough for the 360dp list and a detail pane of at least 480dp beside it.
private val TwoPaneMinWidth = 840.dp
private val ListPaneWidth = 360.dp

@Composable
internal fun PlaylistLibraryScreen(
    onBack: () -> Unit,
    onPlaylistClick: (Int) -> Unit,
    viewModel: PlaylistLibraryViewModel = koinViewModel(),
) {
    var selectedId by rememberSaveable { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = { PlaylistTopBar(stringResource(Res.string.playlist_label), onBack) },
        containerColor = Color.Transparent,
    ) { padding ->
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(appBackgroundGradient())
                .padding(padding),
        ) {
            val twoPane = maxWidth >= TwoPaneMinWidth
            LaunchedEffect(twoPane) {
                // The window narrowed (rotation, split screen) with a playlist open beside the list: keep it open.
                if (!twoPane) {
                    selectedId?.let {
                        selectedId = null
                        onPlaylistClick(it)
                    }
                }
            }
            if (twoPane) {
                Row(Modifier.fillMaxSize()) {
                    PlaylistLibraryList(
                        viewModel = viewModel,
                        onPlaylistClick = { selectedId = it },
                        selectedId = selectedId,
                        modifier = Modifier.width(ListPaneWidth).fillMaxHeight(),
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        when (val id = selectedId) {
                            null -> ErrorView(message = Res.string.playlist_choose, icon = Icons.Outlined.LibraryMusic)
                            else ->
                                key(id) {
                                    val detail: PlaylistDetailViewModel = koinViewModel(key = "playlist-$id") { parametersOf(id) }
                                    PlaylistDetailContent(id, detail, Modifier.fillMaxSize())
                                }
                        }
                    }
                }
            } else {
                PlaylistLibraryList(viewModel, onPlaylistClick, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun PlaylistLibraryList(
    viewModel: PlaylistLibraryViewModel,
    onPlaylistClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedId: Int? = null,
) {
    val query by viewModel.query.collectAsState()
    val playlists = viewModel.playlists.collectAsLazyPagingItems()
    val refresh = playlists.loadState.refresh

    Column(modifier.imePadding()) {
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::updateQuery,
            placeholder = { Text(stringResource(Res.string.playlist_search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.updateQuery("") }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(Res.string.playlist_clear_search),
                        )
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                refresh is LoadState.Error ->
                    ErrorView(error = refresh.error, onRetry = playlists::retry)

                refresh is LoadState.NotLoading && playlists.itemCount == 0 ->
                    if (query.isBlank()) {
                        ErrorView(message = Res.string.playlist_empty, icon = Icons.Outlined.LibraryMusic)
                    } else {
                        ErrorView(message = Res.string.search_no_results, icon = Icons.Outlined.SearchOff)
                    }

                else ->
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(150.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 12.dp,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (refresh is LoadState.Loading) {
                            items(6) { ShimmerGridItem() }
                        }

                        items(
                            if (refresh is LoadState.Loading) 0 else playlists.itemCount,
                            key = playlists.itemKey { it.id },
                        ) { index ->
                            playlists[index]?.let { playlist ->
                                PlaylistCard(playlist, onClick = { onPlaylistClick(playlist.id) }, selected = playlist.id == selectedId)
                            }
                        }

                        if (playlists.loadState.append is LoadState.Loading) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        }

                        if (playlists.loadState.append is LoadState.Error) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                TextButton(onClick = playlists::retry) {
                                    Text(stringResource(Res.string.retry_text))
                                }
                            }
                        }
                    }
            }
        }
    }
}

package com.islamsenegal.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.cash.paging.compose.collectAsLazyPagingItems
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.back
import com.islamsenegal.shared.search_hint
import com.islamsenegal.shared.search_no_audio
import com.islamsenegal.shared.search_no_results
import com.islamsenegal.shared.search_see_written
import com.islamsenegal.shared.search_start_typing
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ContentKind
import com.islamsenegal.ui.components.common.ContentKindSwitch
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.common.TrackListItem
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem
import com.islamsenegal.ui.screens.writtenfatawa.pagedFatawa
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onWrittenFatwaClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
    playerController: AudioPlayerController = koinInject(),
    downloadRepository: DownloadRepository = koinInject(),
    favoriteRepository: FavoriteRepository = koinInject(),
) {
    val query by viewModel.query.collectAsState()
    val pagingItems = viewModel.tracks.collectAsLazyPagingItems()
    val writtenItems = viewModel.writtenFatawa.collectAsLazyPagingItems()
    val kind by viewModel.kind.collectAsState()
    val counts by viewModel.counts.collectAsState()
    val loadState = pagingItems.loadState
    val currentTrack by playerController.currentTrack.collectAsState()
    val currentTrackId = currentTrack?.id
    val isPlaying by playerController.isPlaying.collectAsState()
    val activeDownloads by downloadRepository.activeDownloads.collectAsState()
    val downloadedIds by downloadRepository.downloadedIds.collectAsState()
    val favoriteIds by favoriteRepository.getAllFavoriteIds().collectAsState(initial = emptySet())
    val ratingController = LocalRatingController.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.back),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                title = {
                    OutlinedTextField(
                        value = query,
                        onValueChange = viewModel::onQueryChange,
                        placeholder = { Text(stringResource(Res.string.search_hint)) },
                        singleLine = true,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onQueryChange("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = null)
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                        shape = RoundedCornerShape(12.dp),
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                modifier = Modifier.padding(end = 8.dp),
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier,
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(brush = appBackgroundGradient())
                    .padding(padding),
        ) {
            if (query.trim().length >= 2) ContentKindSwitch(selected = kind, onSelect = viewModel::onKindChange, counts = counts)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    query.trim().length < 2 -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                )
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = stringResource(Res.string.search_start_typing),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = AppTheme.extendedColors.textSecondary,
                                )
                            }
                        }
                    }

                    kind == ContentKind.Written ->
                        if (writtenItems.itemCount == 0 && writtenItems.loadState.refresh is androidx.paging.LoadState.NotLoading) {
                            NoResults(Res.string.search_no_results)
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize().contentWidth()) { pagedFatawa(writtenItems, onWrittenFatwaClick) }
                        }

                    loadState.refresh is androidx.paging.LoadState.Loading && pagingItems.itemCount == 0 -> {
                        LazyColumn(modifier = Modifier.fillMaxSize().contentWidth()) {
                            items(8) { ShimmerTrackItem() }
                        }
                    }

                    loadState.refresh is androidx.paging.LoadState.Error && pagingItems.itemCount == 0 -> {
                        val error = (loadState.refresh as androidx.paging.LoadState.Error).error
                        ErrorView(error = error, onRetry = { pagingItems.retry() })
                    }

                    pagingItems.itemCount == 0 && (counts[ContentKind.Written] ?: 0) > 0 ->
                        NoResults(Res.string.search_no_audio) {
                            TextButton(onClick = { viewModel.onKindChange(ContentKind.Written) }) {
                                Text(stringResource(Res.string.search_see_written))
                            }
                        }

                    pagingItems.itemCount == 0 -> NoResults(Res.string.search_no_results)

                    else -> {
                        LazyColumn(modifier = Modifier.fillMaxSize().contentWidth()) {
                            items(
                                count = pagingItems.itemCount,
                                key = { index -> "track-$index" },
                            ) { index ->
                                val track = pagingItems[index]
                                track?.let {
                                    val trackId = it.id ?: 0
                                    val dlState =
                                        activeDownloads[trackId]
                                            ?: if (trackId in downloadedIds) {
                                                DownloadState.Completed
                                            } else {
                                                DownloadState.Idle
                                            }
                                    TrackListItem(
                                        track = it,
                                        isCurrentlyPlaying = currentTrackId == it.id,
                                        onClick = {
                                            val allTracks =
                                                (0 until pagingItems.itemCount)
                                                    .mapNotNull { i -> pagingItems[i] }
                                            viewModel.onTrackClicked(it, allTracks, index)
                                        },
                                        isPlaying = isPlaying && currentTrackId == it.id,
                                        isFavorite = trackId in favoriteIds,
                                        onFavoriteClick = {
                                            val isAdding = trackId !in favoriteIds
                                            scope.launch(Dispatchers.IO) {
                                                favoriteRepository.toggleFavorite(it)
                                            }
                                            if (isAdding) ratingController.onFavoriteAdded()
                                        },
                                        downloadState = dlState,
                                        onDownloadClick = {
                                            downloadRepository.downloadTrack(it)
                                        },
                                        onDeleteDownloadClick = {
                                            downloadRepository.deleteDownload(trackId)
                                        },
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
    }
}

@Composable
private fun NoResults(
    message: StringResource,
    action: (@Composable () -> Unit)? = null,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodyLarge,
                color = AppTheme.extendedColors.textSecondary,
            )
            action?.invoke()
        }
    }
}

package com.islamsenegal.ui.screens.fatawa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.cash.paging.compose.collectAsLazyPagingItems
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.back
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.common.RefreshContent
import com.islamsenegal.ui.components.common.TrackListItem
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FatawaDetailsScreen(
    categoryName: String,
    onBack: () -> Unit,
    viewModel: FatawaDetailsViewModel,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = categoryName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.back),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier,
    ) { padding ->
        FatawaDetailsContent(
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize().background(brush = appBackgroundGradient()).padding(padding),
        )
    }
}

/** A fatawa category's tracks: the screen's body, and the detail pane beside the categories on wide windows. */
@Composable
fun FatawaDetailsContent(
    viewModel: FatawaDetailsViewModel,
    modifier: Modifier = Modifier,
    playerController: AudioPlayerController = koinInject(),
    downloadRepository: DownloadRepository = koinInject(),
    favoriteRepository: FavoriteRepository = koinInject(),
) {
    val pagingItems = viewModel.tracks.collectAsLazyPagingItems()
    val loadState = pagingItems.loadState
    val currentTrack by playerController.currentTrack.collectAsState()
    val currentTrackId = currentTrack?.id
    val isPlaying by playerController.isPlaying.collectAsState()
    val activeDownloads by downloadRepository.activeDownloads.collectAsState()
    val downloadedIds by downloadRepository.downloadedIds.collectAsState()
    val favoriteIds by favoriteRepository.getAllFavoriteIds().collectAsState(initial = emptySet())
    val ratingController = LocalRatingController.current
    val scope = rememberCoroutineScope()

    RefreshContent(
        pagingItems = pagingItems,
        modifier = modifier,
    ) {
        when {
            loadState.refresh is androidx.paging.LoadState.Loading && pagingItems.itemCount == 0 -> {
                LazyColumn(modifier = Modifier.fillMaxSize().contentWidth()) {
                    items(8) { ShimmerTrackItem() }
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
                LazyColumn(modifier = Modifier.fillMaxSize().contentWidth()) {
                    items(
                        count = pagingItems.itemCount,
                        key = { index -> index },
                    ) { index ->
                        val track = pagingItems[index]
                        track?.let {
                            val trackDlState =
                                activeDownloads[it.id ?: 0]
                                    ?: if ((it.id ?: 0) in downloadedIds) {
                                        DownloadState.Completed
                                    } else {
                                        DownloadState.Idle
                                    }
                            TrackListItem(
                                track = it,
                                isCurrentlyPlaying = currentTrackId == it.id,
                                onClick = { viewModel.onTrackClicked(it) },
                                isPlaying = isPlaying && currentTrackId == it.id,
                                isFavorite = (it.id ?: 0) in favoriteIds,
                                onFavoriteClick = {
                                    val isAdding = (it.id ?: 0) !in favoriteIds
                                    scope.launch(Dispatchers.IO) {
                                        favoriteRepository.toggleFavorite(it)
                                    }
                                    if (isAdding) ratingController.onFavoriteAdded()
                                },
                                downloadState = trackDlState,
                                onDownloadClick = {
                                    downloadRepository.downloadTrack(it)
                                },
                                onDeleteDownloadClick = {
                                    it.id?.let { id -> downloadRepository.deleteDownload(id) }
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

package com.islamsenegal.ui.screens.postlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cash.paging.compose.LazyPagingItems
import app.cash.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.history.listeningHistoryEntry
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.play
import com.islamsenegal.shared.recently_added
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.common.TrackListItem
import com.islamsenegal.ui.components.common.TrackListeningStatus
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.components.common.photoTextScrim
import com.islamsenegal.ui.components.shimmer.ShimmerHeaderItem
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostListScreen(
    playlistSection: @Composable () -> Unit,
    onRefreshPlaylists: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PostListViewModel = koinViewModel(),
    playerController: AudioPlayerController = koinInject(),
    downloadRepository: DownloadRepository = koinInject(),
    favoriteRepository: FavoriteRepository = koinInject(),
) {
    val pagingItems: LazyPagingItems<AudioTrack> = viewModel.tracks.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    val currentTrack by playerController.currentTrack.collectAsState()
    val currentTrackId = currentTrack?.id
    val isPlaying by playerController.isPlaying.collectAsState()
    val activeDownloads by downloadRepository.activeDownloads.collectAsState()
    val downloadedIds by downloadRepository.downloadedIds.collectAsState()
    val favoriteIds by favoriteRepository.getAllFavoriteIds().collectAsState(initial = emptySet())
    val ratingController = LocalRatingController.current
    val scope = rememberCoroutineScope()

    val loadState = pagingItems.loadState
    val isRefreshing = loadState.refresh is androidx.paging.LoadState.Loading && pagingItems.itemCount > 0

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            pagingItems.refresh()
            onRefreshPlaylists()
        },
        modifier = modifier.fillMaxSize(),
    ) {
        when {
            loadState.refresh is androidx.paging.LoadState.Loading && pagingItems.itemCount == 0 -> {
                LazyColumn(modifier = Modifier.fillMaxSize().contentWidth()) {
                    item { ShimmerHeaderItem() }
                    item(key = "playlist") { playlistSection() }
                    items(6) { ShimmerTrackItem() }
                }
            }

            loadState.refresh is androidx.paging.LoadState.Error && pagingItems.itemCount == 0 -> {
                val error = (loadState.refresh as androidx.paging.LoadState.Error).error
                Column(modifier = Modifier.fillMaxSize().contentWidth()) {
                    playlistSection()
                    ErrorView(
                        error = error,
                        onRetry = { pagingItems.retry() },
                    )
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().contentWidth(),
                ) {
                    // Featured header card
                    if (pagingItems.itemCount > 0) {
                        item(key = "header") {
                            val firstTrack = pagingItems[0]
                            firstTrack?.let {
                                FeaturedHeaderItem(
                                    track = it,
                                    onClick = {
                                        val allTracks =
                                            (0 until pagingItems.itemCount)
                                                .mapNotNull { i -> pagingItems[i] }
                                        viewModel.onTrackClicked(it, allTracks, 0)
                                    },
                                )
                            }
                        }
                    }

                    item(key = "playlist") { playlistSection() }

                    // Section title
                    if (pagingItems.itemCount > 1) {
                        item(key = "section_title") {
                            Text(
                                text = stringResource(Res.string.recently_added),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                    }

                    // Track items
                    val startIndex = if (pagingItems.itemCount > 0) 1 else 0
                    items(
                        count = (pagingItems.itemCount - startIndex).coerceAtLeast(0),
                        key = { index -> index },
                    ) { index ->
                        val actualIndex = index + startIndex
                        val track = pagingItems[actualIndex]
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
                                isPlaying = isPlaying && currentTrackId == it.id,
                                onClick = {
                                    val allTracks =
                                        (0 until pagingItems.itemCount)
                                            .mapNotNull { i -> pagingItems[i] }
                                    viewModel.onTrackClicked(it, allTracks, actualIndex)
                                },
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
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClickLabel = stringResource(Res.string.play), role = Role.Button, onClick = onClick),
    ) {
        // Background image
        AsyncImage(
            model = track.imageUrl ?: track.author?.photo,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )

        Row(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .photoTextScrim(fade = 32.dp)
                    .padding(start = 20.dp, top = 32.dp, end = 20.dp, bottom = 20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title ?: "",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                track.authorDisplayName?.let { author ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = author,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                listeningHistoryEntry(track.id)?.let {
                    TrackListeningStatus(
                        entry = it,
                        textColor = Color.White,
                        progressColor = Color.White,
                        trackColor = Color.White.copy(alpha = 0.35f),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            // Play button - larger and more prominent
            Box(
                modifier =
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

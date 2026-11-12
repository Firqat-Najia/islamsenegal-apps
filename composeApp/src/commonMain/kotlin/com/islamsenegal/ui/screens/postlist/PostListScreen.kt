package com.islamsenegal.ui.screens.postlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cash.paging.compose.LazyPagingItems
import app.cash.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.recently_added
import com.islamsenegal.ui.app.OrangeAccent
import com.islamsenegal.ui.app.TealDark
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.common.TrackListItem
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.components.shimmer.ShimmerHeaderItem
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem
import com.islamsenegal.ui.util.localizedDigits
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
                                    index = 1,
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
    index: Int,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onClick),
    ) {
        // Background image
        AsyncImage(
            model = track.imageUrl ?: track.author?.photo,
            contentDescription = track.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        // Dual gradient overlay - bottom heavy for text readability
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    TealDark.copy(alpha = 0.3f),
                                    Color.Transparent,
                                    TealDark.copy(alpha = 0.9f),
                                ),
                            startY = 0f,
                            endY = Float.POSITIVE_INFINITY,
                        ),
                    ),
        )

        // Content overlay
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top: featured label
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "#" + localizedDigits(index.toString().padStart(2, '0')),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 36.sp,
                )
            }

            // Bottom: title, author, play button
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            color = Color.White.copy(alpha = 0.75f),
                            maxLines = 1,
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
                            .background(OrangeAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

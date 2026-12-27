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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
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
import com.islamsenegal.shared.available_offline
import com.islamsenegal.shared.error_network
import com.islamsenegal.shared.recently_added
import com.islamsenegal.ui.app.TealDark
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.common.RefreshContent
import com.islamsenegal.ui.components.common.TrackListItem
import com.islamsenegal.ui.components.common.TrackListeningStatus
import com.islamsenegal.ui.components.common.browsingError
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.components.common.photoTextScrim
import com.islamsenegal.ui.components.shimmer.ShimmerHeaderItem
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem
import com.islamsenegal.ui.util.errorMessageRes
import com.islamsenegal.ui.util.localizedDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PostListScreen(
    playlistSection: @Composable () -> Unit,
    onRefreshPlaylists: () -> Unit,
    promotionsError: Throwable?,
    onDownloadsClick: () -> Unit,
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
    val saved by viewModel.savedTracks.collectAsState()
    val fallback = saved.takeIf { pagingItems.itemCount == 0 && loadState.refresh !is LoadState.NotLoading }
    val tracks = fallback ?: pagingItems.itemSnapshotList.items
    val isRefreshing = loadState.refresh is LoadState.Loading && tracks.isNotEmpty()
    val trackError = (loadState.refresh as? LoadState.Error)?.error ?: (loadState.append as? LoadState.Error)?.error
    val retry = {
        if (trackError != null) pagingItems.retry()
        if (promotionsError != null) onRefreshPlaylists()
    }
    val error = browsingError(trackError ?: promotionsError, isRefreshing, retry)
    val offline = errorMessageRes(error) == Res.string.error_network
    val offlineIds = downloadedIds.takeIf { offline }

    RefreshContent(
        isRefreshing = isRefreshing,
        error = error.takeIf { tracks.isNotEmpty() || loadState.refresh !is LoadState.Error },
        onRetry = retry,
        onRefresh = {
            pagingItems.refresh()
            onRefreshPlaylists()
        },
        modifier = modifier.fillMaxSize().contentWidth(),
    ) {
        when {
            loadState.refresh is LoadState.Loading && tracks.isEmpty() -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item { ShimmerHeaderItem() }
                    item(key = "playlist") { playlistSection() }
                    items(6) { ShimmerTrackItem() }
                }
            }

            loadState.refresh is LoadState.Error && tracks.isEmpty() -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    playlistSection()
                    ErrorView(
                        error = error,
                        onRetry = retry,
                        onDownloadsClick = onDownloadsClick.takeIf { offline },
                    )
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // Featured header card
                    if (tracks.isNotEmpty()) {
                        item(key = "header") {
                            val firstTrack = fallback?.first() ?: pagingItems[0]
                            firstTrack?.let {
                                FeaturedHeaderItem(
                                    track = it,
                                    index = 1,
                                    offline = offline,
                                    downloaded = it.id in downloadedIds,
                                    onClick = { viewModel.onTrackClicked(tracks, it, offlineIds) },
                                )
                            }
                        }
                    }

                    item(key = "playlist") { playlistSection() }

                    // Section title
                    if (tracks.size > 1) {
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
                    items(
                        count = (tracks.size - 1).coerceAtLeast(0),
                        key = { index -> index },
                    ) { index ->
                        val actualIndex = index + 1
                        val track = fallback?.get(actualIndex) ?: pagingItems[actualIndex]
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
                                offline = offline,
                                isCurrentlyPlaying = currentTrackId == it.id,
                                isPlaying = isPlaying && currentTrackId == it.id,
                                onClick = { viewModel.onTrackClicked(tracks, it, offlineIds) },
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
                    if (loadState.append is LoadState.Loading) {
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
    offline: Boolean,
    downloaded: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(enabled = !offline || downloaded, onClick = onClick),
    ) {
        // Background image
        AsyncImage(
            model = track.imageUrl ?: track.author?.photo,
            contentDescription = track.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        // Soft top shade for the decorative rank numeral
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(Brush.verticalGradient(listOf(TealDark.copy(alpha = 0.3f), Color.Transparent))),
        )

        // Content overlay
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top: rank numeral, decorative (the list order already says it)
            Row(
                modifier = Modifier.padding(20.dp).clearAndSetSemantics {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
                modifier =
                    Modifier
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

                if (offline && !downloaded) return@Row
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
                        contentDescription = if (downloaded) stringResource(Res.string.available_offline) else null,
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

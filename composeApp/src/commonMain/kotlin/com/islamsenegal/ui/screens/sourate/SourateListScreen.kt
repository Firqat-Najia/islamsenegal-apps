package com.islamsenegal.ui.screens.sourate

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cash.paging.compose.collectAsLazyPagingItems
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Track
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.add_to_favorites
import com.islamsenegal.shared.back
import com.islamsenegal.shared.remove_from_favorites
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.DownloadButton
import com.islamsenegal.ui.components.common.EqualizerAnimation
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.common.RefreshContent
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem
import com.islamsenegal.ui.util.localizedDigits
import com.islamsenegal.ui.util.localizedNumber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourateListScreen(
    playlistTitle: String,
    onBack: () -> Unit,
    viewModel: SourateListViewModel,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = playlistTitle,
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
        SourateListContent(
            playlistTitle = playlistTitle,
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize().background(brush = appBackgroundGradient()).padding(padding),
        )
    }
}

/** A reciter's tracks: the screen's body, and the detail pane beside the Quran list on wide windows. */
@Composable
fun SourateListContent(
    playlistTitle: String,
    viewModel: SourateListViewModel,
    modifier: Modifier = Modifier,
    favoriteRepository: FavoriteRepository = koinInject(),
    downloadRepository: DownloadRepository = koinInject(),
    playerController: AudioPlayerController = koinInject(),
) {
    val pagingItems = viewModel.tracks.collectAsLazyPagingItems()
    val loadState = pagingItems.loadState
    val favoriteIds by favoriteRepository.getAllFavoriteIds().collectAsState(initial = emptySet())
    val activeDownloads by downloadRepository.activeDownloads.collectAsState()
    val downloadedIds by downloadRepository.downloadedIds.collectAsState()
    val currentTrack by playerController.currentTrack.collectAsState()
    val isPlaying by playerController.isPlaying.collectAsState()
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
                            val trackId = it.id ?: 0
                            val isFav = trackId in favoriteIds
                            val isCurrentTrack = currentTrack?.id == it.id
                            val dlState =
                                activeDownloads[trackId]
                                    ?: if (trackId in downloadedIds) {
                                        DownloadState.Completed
                                    } else {
                                        DownloadState.Idle
                                    }
                            val audioTrack =
                                AudioTrack(
                                    id = it.id,
                                    title = it.title,
                                    audioUrl = it.audioUrl,
                                    sdAudioUrl = it.sdAudioUrl,
                                    imageUrl = it.imageUrl,
                                    duration = it.duration,
                                )
                            SourateItem(
                                track = it,
                                index = index + 1,
                                isFavorite = isFav,
                                isCurrentlyPlaying = isCurrentTrack,
                                isPlaying = isPlaying && isCurrentTrack,
                                downloadState = dlState,
                                onClick = {
                                    val loaded = pagingItems.itemSnapshotList.items
                                    viewModel.onTrackClicked(loaded, loaded.indexOf(it), playlistTitle)
                                },
                                onFavoriteClick = {
                                    scope.launch(Dispatchers.IO) {
                                        favoriteRepository.toggleFavorite(audioTrack)
                                    }
                                    if (!isFav) ratingController.onFavoriteAdded()
                                },
                                onDownloadClick = {
                                    downloadRepository.downloadTrack(audioTrack)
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
private fun SourateItem(
    track: Track,
    index: Int,
    isFavorite: Boolean,
    isCurrentlyPlaying: Boolean,
    isPlaying: Boolean,
    downloadState: DownloadState,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onDeleteDownloadClick: () -> Unit,
) {
    val extended = AppTheme.extendedColors

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Number badge - rounded square
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isCurrentlyPlaying) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        } else {
                            extended.tealSurface
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            if (isCurrentlyPlaying) {
                EqualizerAnimation(
                    isPlaying = isPlaying,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Text(
                    text = localizedNumber(index),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Spacer(Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title ?: "",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCurrentlyPlaying) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color =
                    if (isCurrentlyPlaying) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
            )
            track.durationRendered?.let { duration ->
                Text(
                    text = localizedDigits(duration),
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.textSecondary,
                    fontSize = 12.sp,
                )
            }
        }

        // Favorite button
        IconButton(
            onClick = onFavoriteClick,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription =
                    stringResource(
                        if (isFavorite) Res.string.remove_from_favorites else Res.string.add_to_favorites,
                    ),
                modifier = Modifier.size(20.dp),
                tint = if (isFavorite) extended.accentOrange else extended.iconMuted,
            )
        }

        // Download button
        DownloadButton(
            downloadState = downloadState,
            onDownloadClick = onDownloadClick,
            onDeleteClick = onDeleteDownloadClick,
            modifier = Modifier.size(36.dp),
        )

        // Play icon; the current track shows the equalizer in its badge instead, and keeps the slot so its icons stay aligned.
        if (isCurrentlyPlaying) {
            Spacer(Modifier.size(32.dp))
        } else {
            Box(
                modifier =
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(extended.accentOrange.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = extended.accentOrange,
                )
            }
        }
    }
}

package com.islamsenegal.ui.screens.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.history.LocalListeningHistory
import com.islamsenegal.history.playlistContinuationIndex
import com.islamsenegal.links.AppLinks
import com.islamsenegal.links.LinkTarget
import com.islamsenegal.platform.ShareHandler
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.PlayerState
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.playlist_label
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ContentMaxWidth
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.common.RefreshContent
import com.islamsenegal.ui.components.common.TrackListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun PlaylistDetailScreen(
    playlistId: Int,
    onBack: () -> Unit,
    viewModel: PlaylistDetailViewModel,
) {
    val state by viewModel.state.collectAsState()
    val detail = (state as? PlaylistDetailState.Loaded)?.detail
    val listState = rememberLazyListState()
    // The header shows the title; the bar takes it over once the header scrolls away.
    val headerHidden by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    Scaffold(
        topBar = {
            val label = stringResource(Res.string.playlist_label)
            PlaylistTopBar(if (headerHidden) detail?.title ?: label else label, onBack)
        },
        containerColor = Color.Transparent,
    ) { padding ->
        PlaylistDetailContent(
            playlistId = playlistId,
            viewModel = viewModel,
            listState = listState,
            modifier = Modifier.fillMaxSize().background(appBackgroundGradient()).padding(padding),
        )
    }
}

/** Shared playlist detail for the full screen and wide-window panes. */
@Composable
internal fun PlaylistDetailContent(
    playlistId: Int,
    viewModel: PlaylistDetailViewModel,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    player: AudioPlayerController = koinInject(),
    favorites: FavoriteRepository = koinInject(),
    downloads: DownloadRepository = koinInject(),
    shareHandler: ShareHandler = koinInject(),
) {
    val state by viewModel.state.collectAsState()
    val currentTrack by player.currentTrack.collectAsState()
    val isPlaying by player.isPlaying.collectAsState()
    val queue by player.queue.collectAsState()
    val currentIndex by player.currentIndex.collectAsState()
    val playerState by player.playerState.collectAsState()
    val favoriteIds by favorites.getAllFavoriteIds().collectAsState(initial = emptySet())
    val isFavoritePlaylist by remember(playlistId) { favorites.isFavoritePlaylist(playlistId) }.collectAsState(initial = false)
    val activeDownloads by downloads.activeDownloads.collectAsState()
    val downloadedIds by downloads.downloadedIds.collectAsState()
    val history = LocalListeningHistory.current
    val rating = LocalRatingController.current
    val scope = rememberCoroutineScope()

    Box(modifier, contentAlignment = Alignment.Center) {
        when (val current = state) {
            PlaylistDetailState.Loading -> CircularProgressIndicator()
            is PlaylistDetailState.Failed -> ErrorView(error = current.error, onRetry = viewModel::load)
            is PlaylistDetailState.Loaded -> {
                RefreshContent(
                    isRefreshing = current.isRefreshing,
                    error = current.refreshError,
                    onRefresh = viewModel::load,
                    onRetry = viewModel::load,
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
                ) {
                    LazyColumn(Modifier.fillMaxSize(), state = listState) {
                        item(key = "header") {
                            val tracks = current.detail.tracks
                            val continuation by remember(tracks, history) {
                                derivedStateOf(structuralEqualityPolicy()) { playlistContinuationIndex(tracks, history.value) }
                            }
                            val playlistQueue =
                                remember(tracks, queue) {
                                    // Tracks added to the end of the queue don't change the active playlist.
                                    queue.size >= tracks.size && tracks.indices.all { tracks[it].id == queue[it].id }
                                }
                            val canResume = playerState == PlayerState.READY || playerState == PlayerState.LOADING
                            val activeTrack =
                                tracks.getOrNull(currentIndex)?.takeIf {
                                    playlistQueue && it.id == currentTrack?.id && (isPlaying || canResume)
                                }
                            val isPlaylistPlaying = activeTrack != null && isPlaying
                            PlaylistHeader(
                                playlist = current.detail,
                                isFavorite = isFavoritePlaylist,
                                onListen = {
                                    when {
                                        isPlaylistPlaying -> player.pause()
                                        activeTrack != null -> player.play()
                                        else -> viewModel.playFrom(continuation ?: 0)
                                    }
                                },
                                isPlaying = isPlaylistPlaying,
                                continuation = activeTrack ?: continuation?.let { tracks[it] },
                                onFavorite = {
                                    val detail = current.detail
                                    scope.launch(
                                        Dispatchers.IO,
                                    ) { favorites.toggleFavoritePlaylist(playlistId, detail.title, detail.coverUrl) }
                                    if (!isFavoritePlaylist) rating.onFavoriteAdded()
                                },
                                onShare = {
                                    val title = current.detail.title
                                    val link = AppLinks.url(LinkTarget.Playlist(playlistId))
                                    shareHandler.share(title, "$title\n$link")
                                },
                            )
                        }
                        itemsIndexed(current.detail.tracks) { index, track ->
                            val isCurrent = track.id == currentTrack?.id
                            val isFavorite = track.id in favoriteIds
                            TrackListItem(
                                track = track,
                                isCurrentlyPlaying = isCurrent,
                                isPlaying = isPlaying && isCurrent,
                                onClick = { viewModel.playFrom(index) },
                                isFavorite = isFavorite,
                                onFavoriteClick = {
                                    scope.launch(Dispatchers.IO) { favorites.toggleFavorite(track) }
                                    if (!isFavorite) rating.onFavoriteAdded()
                                },
                                downloadState =
                                    activeDownloads[track.id]
                                        ?: if (track.id in downloadedIds) DownloadState.Completed else DownloadState.Idle,
                                onDownloadClick = { downloads.downloadTrack(track) },
                                onDeleteDownloadClick = { track.id?.let { downloads.deleteDownload(it) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

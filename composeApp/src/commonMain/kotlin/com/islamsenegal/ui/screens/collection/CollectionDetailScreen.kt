package com.islamsenegal.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.links.AppLinks
import com.islamsenegal.links.LinkTarget
import com.islamsenegal.platform.ShareHandler
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.collection_label
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.common.TrackListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun CollectionDetailScreen(
    collectionId: Int,
    onBack: () -> Unit,
    viewModel: CollectionDetailViewModel,
    player: AudioPlayerController = koinInject(),
    favorites: FavoriteRepository = koinInject(),
    downloads: DownloadRepository = koinInject(),
    shareHandler: ShareHandler = koinInject(),
) {
    val state by viewModel.state.collectAsState()
    val currentTrack by player.currentTrack.collectAsState()
    val isPlaying by player.isPlaying.collectAsState()
    val favoriteIds by favorites.getAllFavoriteIds().collectAsState(initial = emptySet())
    val activeDownloads by downloads.activeDownloads.collectAsState()
    val downloadedIds by downloads.downloadedIds.collectAsState()
    val rating = LocalRatingController.current
    val scope = rememberCoroutineScope()
    val detail = (state as? CollectionDetailState.Loaded)?.detail
    val listState = rememberLazyListState()
    // The header shows the title; the bar takes it over once the header scrolls away.
    val headerHidden by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    Scaffold(
        topBar = {
            val label = stringResource(Res.string.collection_label)
            CollectionTopBar(if (headerHidden) detail?.title ?: label else label, onBack)
        },
        containerColor = Color.Transparent,
    ) { padding ->
        Box(
            Modifier.fillMaxSize().background(appBackgroundGradient()).padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            when (val current = state) {
                CollectionDetailState.Loading -> CircularProgressIndicator()
                is CollectionDetailState.Failed -> ErrorView(error = current.error, onRetry = viewModel::load)
                is CollectionDetailState.Loaded -> {
                    LazyColumn(Modifier.widthIn(max = 680.dp).fillMaxSize(), state = listState) {
                        item(key = "header") {
                            CollectionHeader(
                                collection = current.detail,
                                onListen = { viewModel.playFrom(0) },
                                onShare = {
                                    val title = current.detail.title
                                    val link = AppLinks.url(LinkTarget.Collection(collectionId))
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

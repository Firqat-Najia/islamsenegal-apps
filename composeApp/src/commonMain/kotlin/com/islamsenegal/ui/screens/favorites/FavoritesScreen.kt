package com.islamsenegal.ui.screens.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.back
import com.islamsenegal.shared.downloads
import com.islamsenegal.shared.favorite_playlists
import com.islamsenegal.shared.favorite_tracks
import com.islamsenegal.shared.library_empty
import com.islamsenegal.shared.library_empty_hint
import com.islamsenegal.shared.remove_from_favorites
import com.islamsenegal.shared.tab_library
import com.islamsenegal.shared.written_favorites_empty
import com.islamsenegal.shared.written_favorites_hint
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ContentKind
import com.islamsenegal.ui.components.common.ContentKindSwitch
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.TrackListItem
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.screens.history.HistoryShelf
import com.islamsenegal.ui.screens.history.HistorySnackbar
import com.islamsenegal.ui.screens.history.HistoryViewModel
import com.islamsenegal.ui.screens.writtenfatawa.WrittenFatwaListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onPlaylistClick: (Int) -> Unit,
    onHistoryClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onWrittenFatwaClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = koinViewModel(),
    playerController: AudioPlayerController = koinInject(),
    downloadRepository: DownloadRepository = koinInject(),
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(Res.string.tab_library),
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
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(brush = appBackgroundGradient())
                    .padding(padding),
        ) {
            FavoritesContent(
                viewModel = viewModel,
                playerController = playerController,
                downloadRepository = downloadRepository,
                onPlaylistClick = onPlaylistClick,
                onHistoryClick = onHistoryClick,
                onDownloadsClick = onDownloadsClick,
                onWrittenFatwaClick = onWrittenFatwaClick,
            )
        }
    }
}

@Composable
fun FavoritesTabContent(
    onPlaylistClick: (Int) -> Unit,
    onHistoryClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onWrittenFatwaClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = koinViewModel(),
    playerController: AudioPlayerController = koinInject(),
    downloadRepository: DownloadRepository = koinInject(),
) {
    FavoritesContent(
        viewModel = viewModel,
        playerController = playerController,
        downloadRepository = downloadRepository,
        onPlaylistClick = onPlaylistClick,
        onHistoryClick = onHistoryClick,
        onDownloadsClick = onDownloadsClick,
        onWrittenFatwaClick = onWrittenFatwaClick,
        modifier = modifier,
    )
}

@Composable
private fun FavoritesContent(
    viewModel: FavoritesViewModel,
    playerController: AudioPlayerController,
    downloadRepository: DownloadRepository,
    onPlaylistClick: (Int) -> Unit,
    onHistoryClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onWrittenFatwaClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var kind by rememberSaveable { mutableStateOf(ContentKind.Audio) }
    Column(modifier.fillMaxSize()) {
        ContentKindSwitch(selected = kind, onSelect = { kind = it })
        when (kind) {
            ContentKind.Audio ->
                AudioLibrary(
                    viewModel,
                    playerController,
                    downloadRepository,
                    onPlaylistClick,
                    onHistoryClick,
                    onDownloadsClick,
                    Modifier.weight(1f),
                )
            ContentKind.Written -> WrittenFavorites(viewModel, onWrittenFatwaClick, Modifier.weight(1f))
        }
    }
}

/** Written favourites, removed by swipe or by the heart exactly as audio favourites are. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WrittenFavorites(
    viewModel: FavoritesViewModel,
    onWrittenFatwaClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fatawa by viewModel.writtenFatawa.collectAsState()
    if (fatawa.isEmpty()) {
        ErrorView(
            message = Res.string.written_favorites_empty,
            icon = Icons.Outlined.Description,
            hint = stringResource(Res.string.written_favorites_hint),
            modifier = modifier,
        )
        return
    }
    LazyColumn(modifier = modifier.contentWidth()) {
        items(fatawa, key = { "written-${it.id}" }) { fatwa ->
            val dismissState = rememberSwipeToDismissBoxState()
            if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                LaunchedEffect(Unit) { viewModel.removeWrittenFatwa(fatwa.id) }
            }
            SwipeToDismissBox(
                state = dismissState,
                backgroundContent = {},
                enableDismissFromStartToEnd = false,
                enableDismissFromEndToStart = true,
            ) {
                WrittenFatwaListItem(
                    fatwa = fatwa,
                    onClick = { onWrittenFatwaClick(fatwa.id) },
                    trailing = {
                        IconButton(onClick = { viewModel.removeWrittenFatwa(fatwa.id) }) {
                            Icon(
                                Icons.Filled.Favorite,
                                contentDescription = stringResource(Res.string.remove_from_favorites),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioLibrary(
    viewModel: FavoritesViewModel,
    playerController: AudioPlayerController,
    downloadRepository: DownloadRepository,
    onPlaylistClick: (Int) -> Unit,
    onHistoryClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    modifier: Modifier = Modifier,
    historyViewModel: HistoryViewModel = koinViewModel(),
) {
    val history by historyViewModel.entries.collectAsState()
    val favoritesList by viewModel.favorites.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val currentTrack by playerController.currentTrack.collectAsState()
    val currentTrackId = currentTrack?.id
    val isPlaying by playerController.isPlaying.collectAsState()
    val activeDownloads by downloadRepository.activeDownloads.collectAsState()
    val downloadedIds by downloadRepository.downloadedIds.collectAsState()
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize()) {
        ListItem(
            headlineContent = { Text(stringResource(Res.string.downloads)) },
            leadingContent = { Icon(Icons.Outlined.DownloadForOffline, contentDescription = null) },
            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.contentWidth().clickable(role = Role.Button, onClick = onDownloadsClick),
        )
        if (favoritesList.isEmpty() && playlists.isEmpty() && history.isEmpty()) {
            ErrorView(
                message = Res.string.library_empty,
                icon = Icons.Outlined.Headphones,
                hint = stringResource(Res.string.library_empty_hint),
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f).contentWidth()) {
                // Keep the same first item while history and favorites load independently.
                item(key = "library-sections") {
                    if (history.isNotEmpty()) {
                        HistoryShelf(history, onHistoryClick, historyViewModel::play)
                    }
                    if (playlists.isNotEmpty()) {
                        FavoriteSectionTitle(stringResource(Res.string.favorite_playlists))
                        FavoritePlaylistsRow(playlists, onPlaylistClick, viewModel::removePlaylist)
                    }
                    if (favoritesList.isNotEmpty()) {
                        FavoriteSectionTitle(stringResource(Res.string.favorite_tracks))
                    }
                }
                itemsIndexed(
                    items = favoritesList,
                    key = { _, track -> track.id ?: 0 },
                ) { index, track ->
                    val dismissState = rememberSwipeToDismissBoxState()

                    if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                        LaunchedEffect(Unit) {
                            track.id?.let { viewModel.removeFavorite(it) }
                        }
                    }

                    val trackDlState =
                        activeDownloads[track.id ?: 0]
                            ?: if ((track.id ?: 0) in downloadedIds) {
                                DownloadState.Completed
                            } else {
                                DownloadState.Idle
                            }

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {},
                        enableDismissFromStartToEnd = false,
                        enableDismissFromEndToStart = true,
                    ) {
                        TrackListItem(
                            track = track,
                            isCurrentlyPlaying = currentTrackId == track.id,
                            onClick = {
                                viewModel.onTrackClicked(track, favoritesList, index)
                            },
                            isPlaying = isPlaying && currentTrackId == track.id,
                            isFavorite = true,
                            onFavoriteClick = {
                                track.id?.let { viewModel.removeFavorite(it) }
                            },
                            downloadState = trackDlState,
                            onDownloadClick = {
                                scope.launch(Dispatchers.IO) {
                                    downloadRepository.downloadTrack(track)
                                }
                            },
                            onDeleteDownloadClick = {
                                scope.launch(Dispatchers.IO) {
                                    track.id?.let { downloadRepository.deleteDownload(it) }
                                }
                            },
                        )
                    }
                }
            }
        }
        HistorySnackbar(historyViewModel)
    }
}

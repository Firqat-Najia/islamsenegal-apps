package com.islamsenegal.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.PlaylistSummary
import com.islamsenegal.desktop.resources.desktop_audio_latest
import com.islamsenegal.desktop.resources.desktop_browse
import com.islamsenegal.desktop.resources.desktop_browse_all_audio
import com.islamsenegal.desktop.resources.desktop_browse_featured_playlists
import com.islamsenegal.desktop.resources.desktop_browse_no_featured_playlists
import com.islamsenegal.desktop.resources.desktop_loading
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.toPlayerTrack
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.playlist_view_all
import com.islamsenegal.shared.recently_listened
import com.islamsenegal.shared.search_no_audio
import com.islamsenegal.shared.tab_library
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import com.islamsenegal.desktop.resources.Res as DesktopRes

internal class DesktopBrowsePreview<T> {
    var result by mutableStateOf<Result<List<T>>?>(null)
        private set
    private var attempt by mutableIntStateOf(0)

    fun retry() {
        result = null
        attempt++
    }

    @Composable
    fun Load(fetch: suspend () -> List<T>) {
        LaunchedEffect(attempt) {
            result =
                try {
                    Result.success(catalogueRequest(fetch))
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Result.failure(error)
                }
        }
    }
}

@Composable
internal fun DesktopBrowseHome(
    listState: LazyListState,
    featured: DesktopBrowsePreview<PlaylistSummary>,
    latest: DesktopBrowsePreview<AudioTrack>,
    player: AudioPlayerController,
    library: DesktopLibrary,
    checkpoint: ResumeCheckpoint?,
    pendingTrackId: Int?,
    resumeError: String?,
    historyError: String?,
    restorePlaylistFocus: Boolean,
    onPlaylistFocusRestored: () -> Unit,
    onResume: (ResumeCheckpoint) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenPlaylist: (Int) -> Unit,
    onOpenAudio: () -> Unit,
    onOpenLibrary: () -> Unit,
    onPlayAudio: (List<PlayerTrack>, Int) -> Unit,
    onPlayHistory: (Int, Long) -> Unit,
) {
    val activeTrack by player.currentTrack.collectAsState()
    val playing by player.isPlaying.collectAsState()
    val favoriteIds by library.favoriteIds.collectAsState(emptySet())
    val history by library.recentlyListened.collectAsState(emptyList())
    val latestTracks = latest.result?.getOrNull().orEmpty()
    val recent =
        remember(history, checkpoint?.trackId, latestTracks) {
            val visibleTrackIds = latestTracks.take(3).mapNotNull { it.id?.toLong() }
            history
                .asSequence()
                .filterNot { it.trackId == checkpoint?.trackId?.toLong() || it.trackId in visibleTrackIds }
                .take(2)
                .toList()
        }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 960.dp).fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item("browse-title") {
                    Text(
                        text = stringResource(DesktopRes.string.desktop_browse),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                if (checkpoint != null || resumeError != null) {
                    item("continue-listening") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (checkpoint != null) {
                                ContinueListening(checkpoint, resuming = pendingTrackId != null) { onResume(checkpoint) }
                            }
                            if (resumeError != null) BrowsePlaybackError(resumeError)
                        }
                    }
                }
                item("featured-playlists") {
                    val playlistFocus = remember { FocusRequester() }
                    LaunchedEffect(restorePlaylistFocus) {
                        if (restorePlaylistFocus && playlistFocus.requestFocus()) onPlaylistFocusRestored()
                    }
                    BrowseSection(
                        title = stringResource(DesktopRes.string.desktop_browse_featured_playlists),
                        action = stringResource(Res.string.playlist_view_all),
                        onAction = onOpenPlaylists,
                        actionModifier = Modifier.focusRequester(playlistFocus),
                    ) {
                        BrowsePreviewContent(
                            featured,
                            stringResource(DesktopRes.string.desktop_browse_no_featured_playlists),
                            174.dp,
                        ) { playlists ->
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val count = if (maxWidth >= 540.dp) 3 else 2
                                val width = (maxWidth - 12.dp * (count - 1)) / count
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    playlists.take(count).forEach { playlist ->
                                        Box(Modifier.width(width)) {
                                            PlaylistTile(playlist, showZeroCount = false) { onOpenPlaylist(playlist.id) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item("recently-added-audio") {
                    BrowseSection(
                        title = stringResource(DesktopRes.string.desktop_audio_latest),
                        action = stringResource(DesktopRes.string.desktop_browse_all_audio),
                        onAction = onOpenAudio,
                    ) {
                        BrowsePreviewContent(latest, stringResource(Res.string.search_no_audio), 188.dp) { tracks ->
                            val queue = remember(tracks) { tracks.map(AudioTrack::toPlayerTrack) }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                tracks.take(3).forEachIndexed { index, audio ->
                                    val track = queue[index]
                                    TrackRow(
                                        track = track,
                                        artwork = track.artworkUrl,
                                        active = activeTrack?.id == track.id,
                                        playing = playing,
                                        favorite = track.id in favoriteIds,
                                        onFavorite = { scope.launch { library.toggleTrack(audio) } },
                                        onPlay = { onPlayAudio(queue, index) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (recent.isNotEmpty()) {
                    item("recently-listened") {
                        BrowseSection(
                            title = stringResource(Res.string.recently_listened),
                            action = stringResource(Res.string.tab_library),
                            onAction = onOpenLibrary,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (historyError != null) BrowsePlaybackError(historyError)
                                recent.forEach { entry ->
                                    DesktopHistoryRow(entry, activeTrack?.id, playing, pendingTrackId, onPlayHistory)
                                }
                            }
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun BrowsePlaybackError(message: String) {
    Text(
        text = message,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun BrowseSection(
    title: String,
    action: String,
    onAction: () -> Unit,
    actionModifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var actionFocused by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            TextButton(
                onClick = onAction,
                modifier = actionModifier.onFocusChanged { actionFocused = it.isFocused }.pointerHoverIcon(PointerIcon.Hand),
                border = if (actionFocused) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
            ) {
                Text(action)
            }
        }
        content()
    }
}

@Composable
private fun <T> BrowsePreviewContent(
    preview: DesktopBrowsePreview<T>,
    emptyLabel: String,
    loadingHeight: Dp,
    content: @Composable (List<T>) -> Unit,
) {
    val result = preview.result
    when {
        result == null ->
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(loadingHeight)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(16.dp),
                contentAlignment = Alignment.TopStart,
            ) {
                Text(
                    stringResource(DesktopRes.string.desktop_loading),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        result.isFailure -> CatalogueError(requireNotNull(result.exceptionOrNull()), preview::retry)
        else -> {
            val entries = result.getOrThrow()
            if (entries.isEmpty()) DesktopEmpty(emptyLabel) else content(entries)
        }
    }
}

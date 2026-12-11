package com.islamsenegal.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.desktop.player.DesktopAudioPlayerController
import com.islamsenegal.desktop.resources.desktop_audio
import com.islamsenegal.desktop.resources.desktop_audio_latest
import com.islamsenegal.desktop.resources.desktop_audio_search
import com.islamsenegal.history.LocalListeningHistory
import com.islamsenegal.player.toPlayerTrack
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.search_no_audio
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import com.islamsenegal.desktop.resources.Res as DesktopRes

@Composable
internal fun DesktopAudioScreen(
    catalogue: DesktopCataloguePages<AudioTrack>,
    listState: LazyListState,
    player: DesktopAudioPlayerController,
    library: DesktopLibrary,
) {
    val history = LocalListeningHistory.current
    val tracks = catalogue.items
    val queue = remember(tracks) { tracks.map(AudioTrack::toPlayerTrack) }
    val active by player.currentTrack.collectAsState()
    val playing by player.isPlaying.collectAsState()
    val favorites by library.favoriteIds.collectAsState(emptySet())
    val scope = rememberCoroutineScope()
    val showLatestHeading = catalogue.query.isBlank() && tracks.isNotEmpty()
    PrefetchNextPage(
        enabled = catalogue.hasMore && !catalogue.loading && catalogue.error == null,
        page = catalogue.page,
        nearEnd = {
            val layout = listState.layoutInfo
            val lastTrackIndex = tracks.lastIndex + if (showLatestHeading) 1 else 0
            tracks.isEmpty() ||
                (
                    layout.totalItemsCount == lastTrackIndex + 2 &&
                        (layout.visibleItemsInfo.lastOrNull()?.index ?: -1) >= lastTrackIndex - 3
                )
        },
        loadMore = catalogue::loadMore,
    )

    val insets = pageInsets()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            DesktopCatalogueHeader(
                title = stringResource(DesktopRes.string.desktop_audio),
                query = catalogue.query,
                onQueryChange = catalogue::search,
                searchHint = stringResource(DesktopRes.string.desktop_audio_search),
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = insets.start, end = insets.end, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (showLatestHeading) {
                        item {
                            Text(
                                text = stringResource(DesktopRes.string.desktop_audio_latest),
                                modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    itemsIndexed(tracks, key = { index, _ -> queue[index].id }) { index, audio ->
                        val track = queue[index]
                        val isActive = track.id == active?.id
                        TrackRow(
                            track = track,
                            artwork = track.artworkUrl,
                            active = isActive,
                            playing = playing,
                            favorite = track.id in favorites,
                            onFavorite = { scope.launch { library.toggleTrack(audio) } },
                            onPlay = {
                                if (isActive) {
                                    player.togglePlayPause()
                                } else {
                                    val position = history.value[track.id.toLong()]?.positionMs ?: 0L
                                    player.loadQueueFromPosition(queue, index, position)
                                }
                            },
                        )
                    }
                    item {
                        val error = catalogue.error
                        when {
                            catalogue.loading -> DesktopLoading()
                            error != null -> CatalogueError(error, catalogue::retry)
                            tracks.isEmpty() && !catalogue.hasMore ->
                                Text(
                                    text = stringResource(Res.string.search_no_audio),
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                        }
                    }
                }
                if (tracks.isNotEmpty()) {
                    VerticalScrollbar(
                        adapter = rememberScrollbarAdapter(listState),
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(bottom = 8.dp),
                    )
                }
            }
        }
    }
}

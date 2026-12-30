package com.islamsenegal.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.compose.AsyncImage
import com.islamsenegal.data.models.PlayablePlaylist
import com.islamsenegal.data.models.allowPlainHttpFixture
import com.islamsenegal.data.models.isPlainHttpFixtureAddress
import com.islamsenegal.data.models.webAddress
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.data.remote.createPlatformHttpClient
import com.islamsenegal.desktop.player.DesktopAudioPlayerController
import com.islamsenegal.desktop.player.MacNowPlaying
import com.islamsenegal.desktop.resources.desktop_hide_description
import com.islamsenegal.desktop.resources.desktop_show_description
import com.islamsenegal.history.ListeningHistoryRecorder
import com.islamsenegal.history.LocalListeningHistory
import com.islamsenegal.history.ProvideListeningHistory
import com.islamsenegal.history.listeningHistoryEntry
import com.islamsenegal.history.playlistContinuationIndex
import com.islamsenegal.i18n.localizeDigits
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.plainDescription
import com.islamsenegal.player.toPlayerTrack
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.app_name
import com.islamsenegal.shared.now_playing
import com.islamsenegal.shared.pause
import com.islamsenegal.shared.play
import com.islamsenegal.shared.playlist_continue
import com.islamsenegal.shared.search_no_audio
import com.islamsenegal.shared.tracks_count
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.awt.Dimension
import java.util.prefs.Preferences
import kotlin.system.exitProcess
import com.islamsenegal.desktop.resources.Res as DesktopRes

fun main() {
    val playlistId = System.getenv("ISLAMSENEGAL_DESKTOP_PLAYLIST_ID")?.toIntOrNull()?.takeIf { it > 0 }
    val apiBaseUrl =
        System.getenv("ISLAMSENEGAL_DESKTOP_API_URL")?.trimEnd('/')?.plus("/")
            ?: IslamSenegalApi.DEFAULT_BASE_URL
    if (isPlainHttpFixtureAddress(apiBaseUrl)) allowPlainHttpFixture()
    val player = DesktopAudioPlayerController()
    // A test run names its own node so it never touches the listener's resume point or settings.
    val preferencesNode = System.getenv("ISLAMSENEGAL_DESKTOP_PREFS_NODE")?.takeIf(String::isNotBlank)
    val preferences =
        runCatching {
            if (preferencesNode != null) {
                Preferences.userRoot().node(preferencesNode)
            } else {
                Preferences.userNodeForPackage(DesktopResume::class.java)
            }
        }.getOrNull()
    val resume = DesktopResume(preferences)
    val settings = DesktopSettings(preferences)
    val library = DesktopLibrary.open()
    val scope = CoroutineScope(Dispatchers.IO)
    val nowPlaying = MacNowPlaying.open(player)?.observe(scope)
    val historyRecording =
        ListeningHistoryRecorder(
            record = library.history::record,
            markCompleted = library.history::markCompleted,
        ).start(player.playbackEvents, scope)
    val recording =
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            player.playbackEvents.collect { sample ->
                resume.observe(sample)
                library.observeProgress(sample)
            }
        }

    try {
        createPlatformHttpClient().use { client ->
            val api = IslamSenegalApi(client, apiBaseUrl)
            application(exitProcessOnExit = false) {
                Window(
                    title = stringResource(Res.string.app_name),
                    state = rememberWindowState(width = 880.dp, height = 660.dp),
                    onCloseRequest = ::exitApplication,
                ) {
                    SideEffect { window.minimumSize = Dimension(380, 420) }
                    var section by remember { mutableStateOf(DesktopSection.Browse) }
                    var firstPlaylist by remember { mutableStateOf(playlistId) }
                    key(settings.language) {
                        DesktopTheme(settings) {
                            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                ProvideListeningHistory(library.history) {
                                    DesktopListening(api, player, resume, firstPlaylist, library, settings, section) { next ->
                                        firstPlaylist = null
                                        section = next
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } finally {
        runBlocking {
            nowPlaying?.cancelAndJoin()
            recording.cancelAndJoin()
            historyRecording.cancelAndJoin()
        }
        resume.write()
        try {
            library.close()
        } finally {
            player.release()
            player.awaitRelease()
        }
    }
    exitProcess(0)
}

@Composable
internal fun PlaylistWindow(
    api: IslamSenegalApi,
    playlistId: Int,
    player: DesktopAudioPlayerController,
    library: DesktopLibrary,
) {
    var attempt by remember(playlistId) { mutableIntStateOf(0) }
    val result by produceState<Result<PlayablePlaylist>?>(null, playlistId, attempt) {
        value = null
        value =
            try {
                Result.success(catalogueRequest { api.fetchPlayablePlaylist(playlistId) })
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
    }

    val playlist = result?.getOrNull()
    when {
        playlist != null -> PlaylistContent(playlistId, playlist, player, library)
        result == null -> Box(Modifier.padding(24.dp)) { DesktopLoading() }
        else -> Box(Modifier.padding(24.dp)) { CatalogueError(requireNotNull(result?.exceptionOrNull())) { attempt++ } }
    }
}

@Composable
private fun PlaylistContent(
    playlistId: Int,
    playlist: PlayablePlaylist,
    player: DesktopAudioPlayerController,
    library: DesktopLibrary,
) {
    val tracks =
        remember(playlist) {
            playlist.tracks
                .filter { it.id != null && !it.audioUrl.isNullOrBlank() }
        }
    val queueTracks =
        remember(tracks, playlist.coverUrl) {
            tracks.map { audio ->
                val track = audio.toPlayerTrack()
                track.copy(artworkUrl = track.artworkUrl ?: playlist.coverUrl)
            }
        }
    val activeTrack by player.currentTrack.collectAsState()
    val playing by player.isPlaying.collectAsState()
    val history = LocalListeningHistory.current
    val favoriteIds by library.favoriteIds.collectAsState(emptySet())
    val favoritePlaylist by remember(playlistId) { library.savedPlaylist(playlistId) }.collectAsState(false)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        val insets = pageInsets()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = insets.start, top = 8.dp, end = insets.end, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    val continuation by remember(tracks, history) {
                        derivedStateOf(structuralEqualityPolicy()) { playlistContinuationIndex(tracks, history.value) }
                    }
                    val index = continuation
                    PlaylistHeader(
                        playlist = playlist,
                        playableCount = tracks.size,
                        favorite = favoritePlaylist,
                        onFavorite = { scope.launch { library.togglePlaylist(playlistId, playlist.title, playlist.coverUrl) } },
                        continueTrack = index?.let { queueTracks[it] },
                        onContinue = {
                            index?.let {
                                val position = history.value[queueTracks[it].id.toLong()]?.positionMs ?: 0L
                                player.loadQueueFromPosition(queueTracks, it, position)
                            }
                        },
                    )
                }
                if (tracks.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(Res.string.search_no_audio),
                            modifier = Modifier.padding(vertical = 24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                itemsIndexed(tracks) { index, audio ->
                    val track = queueTracks[index]
                    TrackRow(
                        track = track,
                        artwork = track.artworkUrl,
                        active = track.id == activeTrack?.id,
                        playing = playing,
                        favorite = track.id in favoriteIds,
                        onFavorite = { scope.launch { library.toggleTrack(audio) } },
                        onPlay = {
                            if (track.id == activeTrack?.id) {
                                player.togglePlayPause()
                            } else {
                                val position = history.value[track.id.toLong()]?.positionMs ?: 0L
                                player.loadQueueFromPosition(queueTracks, index, position)
                            }
                        },
                    )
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
private fun PlaylistHeader(
    playlist: PlayablePlaylist,
    playableCount: Int,
    favorite: Boolean,
    onFavorite: () -> Unit,
    continueTrack: PlayerTrack?,
    onContinue: () -> Unit,
) {
    val count = pluralStringResource(Res.plurals.tracks_count, playableCount, localizedDigits(playableCount.toString()))
    val duration = playlist.durationMs?.takeIf { it > 0 }?.let { localizedDuration(it) }
    val description = remember(playlist.description) { plainDescription(playlist.description) }
    var expanded by remember(playlist) { mutableStateOf(false) }
    var hasMore by remember(description) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, desktopColors.cardBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(playlist.coverUrl, Modifier.size(94.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = playlist.title,
                        modifier = Modifier.fillMaxWidth().semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = listOfNotNull(count, duration).joinToString(" · "),
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FavoriteButton(favorite, onFavorite)
            }
            if (continueTrack != null) {
                TextButton(onClick = onContinue, modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(stringResource(Res.string.playlist_continue))
                        Text(
                            text = continueTrack.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (description != null) {
                SelectionContainer {
                    Text(
                        text = description,
                        modifier = Modifier.widthIn(max = 720.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { if (!expanded) hasMore = it.hasVisualOverflow },
                    )
                }
                if (expanded || hasMore) {
                    TextButton(onClick = { expanded = !expanded }) {
                        Text(
                            stringResource(
                                if (expanded) DesktopRes.string.desktop_hide_description else DesktopRes.string.desktop_show_description,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackRow(
    track: PlayerTrack,
    artwork: String?,
    active: Boolean,
    playing: Boolean,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onPlay: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val playLabel = stringResource(if (active && playing) Res.string.pause else Res.string.play)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val containerColor =
        when {
            active -> colors.surfaceVariant
            hovered -> extended.hoverSurface
            else -> colors.surface
        }
    val borderColor =
        when {
            focused -> colors.primary
            active -> colors.primary.copy(alpha = 0.35f)
            else -> extended.cardBorder
        }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .hoverable(interactionSource)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .onFocusVisibleChanged { focused = it }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = playLabel,
                            onClick = onPlay,
                        ).padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(artwork, Modifier.size(42.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = track.title,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TrackMetadata(track.artist, track.durationMs)
                    listeningHistoryEntry(track.id)?.let { DesktopListeningStatus(it) }
                }
                if (active) {
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playing) DesktopIcons.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(if (playing) Res.string.now_playing else Res.string.play),
                            tint = colors.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.size(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (hovered) colors.primary else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            FavoriteButton(favorite, onFavorite)
        }
    }
}

@Composable
internal fun TrackMetadata(
    artist: String,
    durationMs: Long = 0,
) {
    val duration = durationMs.takeIf { it > 0 }?.let { localizedDuration(it) }
    Text(
        text = listOfNotNull(artist.takeIf { it.isNotBlank() }, duration).joinToString(" · "),
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun Artwork(
    url: String?,
    modifier: Modifier,
    imageAlignment: Alignment = Alignment.Center,
    placeholderTitle: String? = null,
) {
    val source = webAddress(url)
    val colors = MaterialTheme.colorScheme
    val initial = remember(placeholderTitle) { placeholderTitle?.firstOrNull(Char::isLetterOrDigit)?.uppercase() }
    BoxWithConstraints(
        modifier.clip(RoundedCornerShape(8.dp)).background(if (initial != null) colors.secondaryContainer else colors.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        // Without a cover a tile shows its title's initial, sized to the tile, instead of a tiny icon.
        val side = minOf(maxWidth, maxHeight)
        if (initial != null) {
            Text(
                text = initial,
                style =
                    MaterialTheme.typography.displaySmall.copy(
                        fontSize = (side.value * 0.38f).sp,
                        lineHeight = (side.value * 0.38f).sp,
                    ),
                fontWeight = FontWeight.Bold,
                color = colors.primary,
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.List,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size((side * 0.4f).coerceIn(18.dp, 40.dp)),
            )
        }
        if (source != null) {
            AsyncImage(
                model = source,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = imageAlignment,
            )
        }
    }
}

@Composable
internal fun localizedDigits(value: String): String = localizeDigits(value, LocalDesktopLocale.current.toLanguageTag())

@Composable
internal fun localizedDuration(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000
    val hours = totalSeconds / 3600
    val seconds = (totalSeconds % 60).toString().padStart(2, '0')
    val minutes = (totalSeconds / 60) % 60
    val time = if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:$seconds" else "$minutes:$seconds"
    return localizedDigits(time)
}

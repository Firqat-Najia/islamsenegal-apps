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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberComponentRectPositionProvider
import androidx.compose.ui.window.rememberWindowState
import coil3.compose.AsyncImage
import com.islamsenegal.data.models.PlayablePlaylist
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.data.remote.createPlatformHttpClient
import com.islamsenegal.desktop.player.DesktopAudioPlayerController
import com.islamsenegal.desktop.player.MacNowPlaying
import com.islamsenegal.desktop.resources.desktop_hide_description
import com.islamsenegal.desktop.resources.desktop_playback_position
import com.islamsenegal.desktop.resources.desktop_show_description
import com.islamsenegal.desktop.resources.desktop_track_description
import com.islamsenegal.history.ListeningHistoryRecorder
import com.islamsenegal.i18n.localizeDigits
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.PLAYBACK_SPEEDS
import com.islamsenegal.player.PlayerState
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.formatPlaybackSpeed
import com.islamsenegal.player.plainDescription
import com.islamsenegal.player.toPlayerTrack
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.app_name
import com.islamsenegal.shared.back_30_seconds
import com.islamsenegal.shared.error_network
import com.islamsenegal.shared.forward_30_seconds
import com.islamsenegal.shared.history_unavailable
import com.islamsenegal.shared.now_playing
import com.islamsenegal.shared.pause
import com.islamsenegal.shared.play
import com.islamsenegal.shared.playback_speed
import com.islamsenegal.shared.player_error
import com.islamsenegal.shared.retry_text
import com.islamsenegal.shared.search_no_audio
import com.islamsenegal.shared.skip_next
import com.islamsenegal.shared.skip_previous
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
    val player = DesktopAudioPlayerController()
    val preferences = runCatching { Preferences.userNodeForPackage(DesktopResume::class.java) }.getOrNull()
    val resume = DesktopResume(preferences)
    val settings = DesktopSettings(preferences)
    val library = DesktopLibrary.open()
    val scope = CoroutineScope(Dispatchers.IO)
    val nowPlaying = MacNowPlaying.open(player)?.observe(scope)
    val historyRecording =
        ListeningHistoryRecorder(record = {
            track,
            time,
            ->
            library.history.record(track, time)
        }).start(player.playbackEvents, scope)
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
    player: AudioPlayerController,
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
    player: AudioPlayerController,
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
                    PlaylistHeader(playlist, tracks.size, favoritePlaylist) {
                        scope.launch { library.togglePlaylist(playlistId, playlist.title, playlist.coverUrl) }
                    }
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
                                player.loadQueue(queueTracks, startIndex = index)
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
private fun TrackMetadata(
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
    val source = url?.takeIf(String::isNotBlank)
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
internal fun PlaybackControls(
    track: PlayerTrack,
    artwork: String?,
    player: AudioPlayerController,
    playerFocus: FocusRequester,
) {
    val playing by player.isPlaying.collectAsState()
    val status by player.playerState.collectAsState()
    val duration by player.durationMs.collectAsState()
    val position by player.progressMs.collectAsState()
    val buffered by player.bufferedPositionMs.collectAsState()
    val speed by player.playbackSpeed.collectAsState()
    val playerError by player.error.collectAsState()
    val queue by player.queue.collectAsState()
    val currentIndex by player.currentIndex.collectAsState()
    var seeking by remember(track.id, duration) { mutableStateOf(false) }
    var seekPosition by remember(track.id, duration) { mutableFloatStateOf(0f) }
    var showDescription by remember(track.id) { mutableStateOf(false) }
    // A press on the info button first dismisses the open popover as an outside click; without
    // this the button's own click would immediately reopen it.
    var descriptionDismissedAt by remember(track.id) { mutableStateOf(0L) }
    val toggleDescription = {
        if (showDescription || System.nanoTime() - descriptionDismissedAt > 300_000_000L) showDescription = !showDescription
    }
    val canSeek = status == PlayerState.READY || status == PlayerState.ENDED
    LaunchedEffect(canSeek) {
        if (!canSeek) seeking = false
    }
    var transportFocused by remember(track) { mutableStateOf(false) }
    val transportModifier =
        Modifier
            .focusRequester(playerFocus)
            .onFocusVisibleChanged { transportFocused = it }
            .border(2.dp, if (transportFocused) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
            .padding(2.dp)
            .pointerHoverIcon(PointerIcon.Hand)

    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth()) {
            HorizontalDivider(color = desktopColors.sidebarDivider)
            val description = track.description
            if (showDescription && description != null) {
                TrackDescriptionPopover(description) {
                    showDescription = false
                    descriptionDismissedAt = System.nanoTime()
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wideBar = maxWidth >= 680.dp
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (wideBar) 20.dp else 16.dp, vertical = if (wideBar) 12.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (wideBar) 4.dp else 6.dp),
                ) {
                    if (wideBar) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(0.34f),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlayingTrackMetadata(track, artwork, true, showDescription, toggleDescription)
                            }
                            Row(
                                modifier = Modifier.weight(0.66f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TransportAction(
                                    status = status,
                                    playing = playing,
                                    canSeek = canSeek,
                                    hasQueue = queue.size > 1,
                                    canPrevious = currentIndex > 0 || position > 3_000,
                                    canNext = currentIndex < queue.lastIndex,
                                    player = player,
                                    modifier = transportModifier,
                                )
                                if (duration > 0) {
                                    Box(Modifier.weight(1f)) {
                                        PlaybackTimeline(
                                            position = if (seeking) seekPosition.toLong() else position,
                                            buffered = buffered,
                                            duration = duration,
                                            enabled = canSeek,
                                            speed = speed,
                                            onSpeedChange = player::setPlaybackSpeed,
                                            onSeek = {
                                                seeking = true
                                                seekPosition = it
                                            },
                                            onSeekFinished = {
                                                if (seeking) {
                                                    player.seekTo(seekPosition.toLong())
                                                    seeking = false
                                                }
                                            },
                                        )
                                    }
                                } else {
                                    PlaybackSpeedSelector(speed, player::setPlaybackSpeed)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlayingTrackMetadata(track, artwork, false, showDescription, toggleDescription)
                            }
                            TransportAction(
                                status = status,
                                playing = playing,
                                canSeek = canSeek,
                                hasQueue = queue.size > 1,
                                canPrevious = currentIndex > 0 || position > 3_000,
                                canNext = currentIndex < queue.lastIndex,
                                player = player,
                                modifier = transportModifier,
                            )
                        }
                        if (duration > 0) {
                            PlaybackTimeline(
                                position = if (seeking) seekPosition.toLong() else position,
                                buffered = buffered,
                                duration = duration,
                                enabled = canSeek,
                                speed = speed,
                                onSpeedChange = player::setPlaybackSpeed,
                                onSeek = {
                                    seeking = true
                                    seekPosition = it
                                },
                                onSeekFinished = {
                                    if (seeking) {
                                        player.seekTo(seekPosition.toLong())
                                        seeking = false
                                    }
                                },
                            )
                        }
                    }
                    if (status == PlayerState.ERROR) {
                        val errorMessage =
                            when (playerError?.code) {
                                DesktopAudioPlayerController.ERROR_NETWORK -> Res.string.error_network
                                DesktopAudioPlayerController.ERROR_UNAVAILABLE -> Res.string.history_unavailable
                                else -> Res.string.player_error
                            }
                        Text(
                            text = stringResource(errorMessage),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackDescriptionPopover(
    description: String,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val closeFocus = remember { FocusRequester() }
    Popup(
        popupPositionProvider =
            rememberComponentRectPositionProvider(
                anchor = Alignment.TopStart,
                alignment = Alignment.TopEnd,
                offset = DpOffset(0.dp, (-8).dp),
            ),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
        onKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                onDismiss()
                true
            } else {
                false
            }
        },
    ) {
        LaunchedEffect(Unit) { closeFocus.requestFocus() }
        Surface(
            // Inset from the window edge on whichever side the reading direction starts.
            modifier = Modifier.padding(horizontal = 12.dp).widthIn(max = 460.dp),
            shape = RoundedCornerShape(14.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, desktopColors.cardBorder),
            shadowElevation = 8.dp,
        ) {
            Column(Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(DesktopRes.string.desktop_track_description),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp).focusRequester(closeFocus).pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(DesktopRes.string.desktop_hide_description),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Box(Modifier.padding(end = 10.dp).heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                    SelectionContainer {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.PlayingTrackMetadata(
    track: PlayerTrack,
    artwork: String?,
    wide: Boolean,
    expanded: Boolean,
    toggleDescription: () -> Unit,
) {
    Artwork(artwork, Modifier.size(if (wide) 46.dp else 42.dp))
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = track.title,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = if (wide) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
        TrackMetadata(track.artist)
    }
    if (!track.description.isNullOrBlank()) {
        val label = stringResource(if (expanded) DesktopRes.string.desktop_hide_description else DesktopRes.string.desktop_show_description)
        DesktopTooltip(label) {
            IconButton(
                onClick = toggleDescription,
                modifier = Modifier.size(36.dp).pointerHoverIcon(PointerIcon.Hand),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = label,
                    tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TransportAction(
    status: PlayerState,
    playing: Boolean,
    canSeek: Boolean,
    hasQueue: Boolean,
    canPrevious: Boolean,
    canNext: Boolean,
    player: AudioPlayerController,
    modifier: Modifier,
) {
    val previousLabel = stringResource(Res.string.skip_previous)
    val nextLabel = stringResource(Res.string.skip_next)
    val back30Label = stringResource(Res.string.back_30_seconds)
    val forward30Label = stringResource(Res.string.forward_30_seconds)
    val toggleLabel = stringResource(if (playing) Res.string.pause else Res.string.play)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasQueue) {
                DesktopTooltip(previousLabel) {
                    IconButton(
                        onClick = player::skipToPrevious,
                        enabled = canPrevious,
                        modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = DesktopIcons.SkipPrevious,
                            contentDescription = previousLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            DesktopTooltip("$back30Label (Alt+←)") {
                IconButton(
                    onClick = player::seekBack,
                    enabled = canSeek,
                    modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Icon(
                        imageVector = DesktopIcons.Replay,
                        contentDescription = back30Label,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            when (status) {
                PlayerState.ERROR -> {
                    TextButton(onClick = player::play, modifier = modifier) {
                        Text(stringResource(Res.string.retry_text))
                    }
                }
                PlayerState.LOADING ->
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                else -> {
                    DesktopTooltip("$toggleLabel (Space · F6)") {
                        FilledIconButton(onClick = player::togglePlayPause, modifier = modifier.size(40.dp)) {
                            Icon(
                                imageVector = if (playing) DesktopIcons.Pause else Icons.Default.PlayArrow,
                                contentDescription = toggleLabel,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
            DesktopTooltip("$forward30Label (Alt+→)") {
                IconButton(
                    onClick = player::seekForward,
                    enabled = canSeek,
                    modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Icon(
                        imageVector = DesktopIcons.Forward,
                        contentDescription = forward30Label,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            if (hasQueue) {
                DesktopTooltip(nextLabel) {
                    IconButton(
                        onClick = player::skipToNext,
                        enabled = canNext,
                        modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = DesktopIcons.SkipNext,
                            contentDescription = nextLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaybackTimeline(
    position: Long,
    buffered: Long,
    duration: Long,
    enabled: Boolean,
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
) {
    val playbackLabel = stringResource(DesktopRes.string.desktop_playback_position)
    val interactionSource = remember { MutableInteractionSource() }
    val colorScheme = MaterialTheme.colorScheme
    val colors = SliderDefaults.colors(inactiveTrackColor = colorScheme.outlineVariant)
    val timeStyle =
        MaterialTheme.typography.labelMedium.copy(
            fontFeatureSettings = "tnum",
            color = colorScheme.onSurfaceVariant,
        )
    val activeFraction = if (duration > 0) (position.coerceIn(0L, duration).toFloat() / duration.toFloat()) else 0f
    val bufferedFraction = if (duration > 0) (buffered.coerceIn(0L, duration).toFloat() / duration.toFloat()) else 0f
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(localizedDuration(position), style = timeStyle)
            Slider(
                value = position.coerceIn(0, duration).toFloat(),
                valueRange = 0f..duration.toFloat(),
                onValueChange = onSeek,
                onValueChangeFinished = onSeekFinished,
                enabled = enabled,
                colors = colors,
                interactionSource = interactionSource,
                thumb = {
                    SliderDefaults.Thumb(
                        interactionSource = interactionSource,
                        colors = colors,
                        enabled = enabled,
                        thumbSize = DpSize(14.dp, 14.dp),
                    )
                },
                track = {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colorScheme.outlineVariant),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (bufferedFraction > 0f) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(bufferedFraction)
                                        .background(colorScheme.primary.copy(alpha = 0.28f)),
                            )
                        }
                        if (activeFraction > 0f) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(activeFraction)
                                        .background(
                                            if (enabled) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.38f),
                                        ),
                            )
                        }
                    }
                },
                modifier =
                    Modifier
                        .weight(1f)
                        .height(32.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .semantics { contentDescription = playbackLabel },
            )
            Text(localizedDuration(duration), style = timeStyle)
            PlaybackSpeedSelector(speed, onSpeedChange)
        }
    }
}

@Composable
private fun PlaybackSpeedSelector(
    speed: Float,
    onSelect: (Float) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val speedDescription = stringResource(Res.string.playback_speed)
    val currentLabel = localizedDigits(formatPlaybackSpeed(speed))
    Box {
        DesktopTooltip(speedDescription) {
            Surface(
                onClick = { expanded = true },
                modifier =
                    Modifier
                        .heightIn(min = 28.dp)
                        .onFocusVisibleChanged { focused = it }
                        .pointerHoverIcon(PointerIcon.Hand)
                        .semantics {
                            contentDescription = speedDescription
                            stateDescription = currentLabel
                        },
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceVariant,
                border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) colors.primary else extended.cardBorder),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = currentLabel,
                        style =
                            MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold,
                            ),
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surface,
            border = BorderStroke(1.dp, extended.cardBorder),
        ) {
            PLAYBACK_SPEEDS.forEach { option ->
                val active = option == speed
                val label = localizedDigits(formatPlaybackSpeed(option))
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            style =
                                MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                        )
                    },
                    trailingIcon =
                        if (active) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                    modifier = Modifier.semantics { selected = active },
                )
            }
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

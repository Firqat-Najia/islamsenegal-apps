package com.islamsenegal.desktop

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.PaginatedResponse
import com.islamsenegal.data.models.PlaylistSummary
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.desktop.player.DesktopAudioPlayerController
import com.islamsenegal.desktop.resources.desktop_audio
import com.islamsenegal.desktop.resources.desktop_browse
import com.islamsenegal.history.LocalListeningHistory
import com.islamsenegal.player.PlayerState
import com.islamsenegal.player.toPlayerTrack
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.app_name
import com.islamsenegal.shared.back
import com.islamsenegal.shared.error_network
import com.islamsenegal.shared.error_server
import com.islamsenegal.shared.history_temporary_error
import com.islamsenegal.shared.history_unavailable
import com.islamsenegal.shared.settings
import com.islamsenegal.shared.tab_fatawa
import com.islamsenegal.shared.tab_library
import com.islamsenegal.shared.tab_quran
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import java.io.IOException
import java.net.SocketTimeoutException
import com.islamsenegal.desktop.resources.Res as DesktopRes

internal enum class DesktopSection(
    val label: StringResource,
    val selectedIcon: () -> ImageVector,
    val unselectedIcon: () -> ImageVector,
) {
    Browse(DesktopRes.string.desktop_browse, { DesktopIcons.BrowseFilled }, { DesktopIcons.BrowseOutlined }),
    Audio(DesktopRes.string.desktop_audio, { Icons.AutoMirrored.Filled.List }, { Icons.AutoMirrored.Filled.List }),
    Quran(Res.string.tab_quran, { DesktopIcons.QuranFilled }, { DesktopIcons.QuranOutlined }),
    Fatawa(Res.string.tab_fatawa, { DesktopIcons.FatawaFilled }, { DesktopIcons.FatawaOutlined }),
    Library(Res.string.tab_library, { DesktopIcons.LibraryFilled }, { DesktopIcons.LibraryOutlined }),
    Settings(Res.string.settings, { DesktopIcons.SettingsFilled }, { DesktopIcons.SettingsOutlined }),
}

@Composable
internal fun DesktopListening(
    api: IslamSenegalApi,
    player: DesktopAudioPlayerController,
    resume: DesktopResume,
    initialPlaylistId: Int?,
    library: DesktopLibrary,
    settings: DesktopSettings,
    section: DesktopSection,
    onSectionChange: (DesktopSection) -> Unit,
) {
    val history = LocalListeningHistory.current
    var playlistId by remember { mutableStateOf(initialPlaylistId) }
    var showPlaylistLibrary by remember { mutableStateOf(false) }
    var playlistLibraryVisited by remember { mutableStateOf(false) }
    var restorePlaylistFocus by remember { mutableStateOf(false) }
    val libraryArticles = remember { mutableStateListOf<Int>() }
    var audioVisited by remember { mutableStateOf(false) }
    var quranVisited by remember { mutableStateOf(false) }
    var returningToSection by remember { mutableStateOf(false) }
    val browse = remember { DesktopCataloguePages(PlaylistSummary::id) }
    val audio = remember { DesktopCataloguePages(AudioTrack::id) }
    val quran = remember { DesktopCataloguePages(PlaylistSummary::id) }
    val featured = remember { DesktopBrowsePreview<PlaylistSummary>() }
    val latest = remember { DesktopBrowsePreview<AudioTrack>() }
    var reciterFilter by remember { mutableStateOf("") }
    val browseHomeList = rememberLazyListState()
    val browseGrid = rememberLazyGridState()
    val audioList = rememberLazyListState()
    val quranGrid = rememberLazyGridState()
    val fatawa = remember { FatawaNavigation() }
    val searchFocus = remember { FocusRequester() }
    val sidebarFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    val playerFocus = remember { FocusRequester() }
    val queueButtonFocus = remember { FocusRequester() }
    val textInputFocus = LocalTextInputFocus.current
    val activeTrack by player.currentTrack.collectAsState()
    val queue by player.queue.collectAsState()
    val canOpenQueue = queue.size > 1 && activeTrack != null
    var queueOpen by remember(canOpenQueue) { mutableStateOf(false) }
    var queueButtonFocused by remember(canOpenQueue) { mutableStateOf(false) }
    var queuePanelFocused by remember(queueOpen) { mutableStateOf(false) }

    fun closeQueue() {
        queueOpen = false
        queueButtonFocus.requestFocus()
    }

    val playing by player.isPlaying.collectAsState()
    val status by player.playerState.collectAsState()
    val savedCheckpoint by resume.checkpoint.collectAsState()
    // Browse keeps the shortcut it opened with until the listener leaves the section: hiding it as
    // soon as playback starts would shift the whole page under the pointer.
    val openingCheckpoint = remember(section) { savedCheckpoint.takeIf { player.currentTrack.value == null } }
    val checkpoint = openingCheckpoint?.takeIf { activeTrack != null || savedCheckpoint?.trackId == it.trackId }
    var pendingTrack by remember { mutableStateOf<TrackRequest?>(null) }
    var playError by remember { mutableStateOf<TrackRequestError?>(null) }

    fun goBack() {
        if (playlistId != null) {
            returningToSection = true
            playlistId = null
        } else if (showPlaylistLibrary) {
            showPlaylistLibrary = false
            restorePlaylistFocus = true
        } else if (libraryArticles.isNotEmpty()) {
            libraryArticles.removeAt(libraryArticles.lastIndex)
            returningToSection = libraryArticles.isEmpty()
        } else if (section == DesktopSection.Fatawa) {
            fatawa.goBack()
            returningToSection = fatawa.current == null
        }
    }

    fun selectSection(next: DesktopSection) {
        if (next == section) {
            if (next == DesktopSection.Fatawa && fatawa.current != null) {
                fatawa.reset()
                returningToSection = true
            } else if (libraryArticles.isNotEmpty()) {
                libraryArticles.clear()
                returningToSection = true
            } else {
                goBack()
            }
        } else {
            onSectionChange(next)
            if (next == DesktopSection.Audio) audioVisited = true
            if (next == DesktopSection.Quran) quranVisited = true
            playlistId = null
            showPlaylistLibrary = false
            restorePlaylistFocus = false
            libraryArticles.clear()
            pendingTrack = null
            playError = null
            returningToSection = false
        }
    }

    fun openPlaylist(id: Int) {
        pendingTrack = null
        playError = null
        playlistId = id
    }

    fun playHistory(
        id: Int,
        position: Long,
    ) {
        playError = null
        if (player.currentTrack.value?.id == id) {
            pendingTrack = null
            player.togglePlayPause()
        } else {
            pendingTrack = TrackRequest(id, position)
        }
    }

    featured.Load {
        api
            .fetchPromotedPlaylists(1)
            .items
            .distinctBy(PlaylistSummary::id)
            .take(3)
    }
    latest.Load {
        api
            .fetchLatestTracks(1)
            .playableAudio()
            .items
            .distinctBy(AudioTrack::id)
    }
    if (playlistLibraryVisited) browse.Load({ browseGrid.scrollToItem(0) }, api::fetchPlaylistLibrary)
    if (audioVisited || section == DesktopSection.Audio) {
        audio.Load({ audioList.scrollToItem(0) }) { page, query ->
            val result = if (query.isBlank()) api.fetchLatestTracks(page) else api.searchTracks(query, page)
            result.playableAudio()
        }
    }
    if (quranVisited) quran.Load({ quranGrid.scrollToItem(0) }) { page, _ -> api.fetchDesktopReciters(page) }
    val requested = pendingTrack
    LaunchedEffect(requested) {
        if (requested == null) return@LaunchedEffect
        try {
            val track = catalogueRequest { api.fetchTrack(requested.trackId) }.toPlayerTrack()
            if (pendingTrack != requested) return@LaunchedEffect
            if (track.id != requested.trackId || track.audioUrl.isBlank()) {
                if (requested.isResumeShortcut) resume.forget(requested.trackId)
                playError = TrackRequestError(Res.string.history_unavailable, requested.isResumeShortcut)
            } else {
                player.loadTrack(track, requested.positionMs)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (pendingTrack != requested) return@LaunchedEffect
            if (error is ResponseException && error.response.status == HttpStatusCode.NotFound) {
                if (requested.isResumeShortcut) resume.forget(requested.trackId)
                playError = TrackRequestError(Res.string.history_unavailable, requested.isResumeShortcut)
            } else {
                playError = TrackRequestError(Res.string.history_temporary_error, requested.isResumeShortcut)
            }
        }
        pendingTrack = null
    }

    val fatawaDetail = fatawa.current.takeIf { section == DesktopSection.Fatawa }
    val inFatawaDetail = fatawaDetail != null
    val libraryArticleId = libraryArticles.lastOrNull()
    val hasDetail = playlistId != null || libraryArticleId != null || inFatawaDetail || showPlaylistLibrary
    val canSeek = status == PlayerState.READY || status == PlayerState.ENDED
    BoxWithConstraints(
        Modifier.fillMaxSize().onPreviewKeyEvent { event ->
            val noModifiers = !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed && !event.isShiftPressed
            if (
                !textInputFocus.isFocused &&
                !queueButtonFocused &&
                !(queueOpen && queuePanelFocused) &&
                noModifiers &&
                event.key == Key.Spacebar &&
                activeTrack != null &&
                status != PlayerState.LOADING
            ) {
                if (event.type == KeyEventType.KeyDown) player.togglePlayPause()
                return@onPreviewKeyEvent true
            }
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val altOnly = event.isAltPressed && !event.isCtrlPressed && !event.isMetaPressed
            when {
                event.key == Key.Escape && queueOpen -> {
                    closeQueue()
                    true
                }
                event.key == Key.Escape && hasDetail -> {
                    goBack()
                    true
                }
                event.key == Key.F6 && activeTrack != null && status != PlayerState.LOADING -> playerFocus.requestFocus()
                !textInputFocus.isFocused && altOnly && event.key == Key.DirectionLeft && activeTrack != null && canSeek -> {
                    player.seekBack()
                    true
                }
                !textInputFocus.isFocused && altOnly && event.key == Key.DirectionRight && activeTrack != null && canSeek -> {
                    player.seekForward()
                    true
                }
                event.key == Key.MediaPlayPause && activeTrack != null && status != PlayerState.LOADING -> {
                    player.togglePlayPause()
                    true
                }
                event.key == Key.MediaPlay && activeTrack != null -> {
                    player.play()
                    true
                }
                event.key == Key.MediaPause && activeTrack != null -> {
                    player.pause()
                    true
                }
                event.key == Key.MediaNext && activeTrack != null -> {
                    player.skipToNext()
                    true
                }
                event.key == Key.MediaPrevious && activeTrack != null -> {
                    player.skipToPrevious()
                    true
                }
                else -> false
            }
        },
    ) {
        val wide = maxWidth >= 800.dp
        val opened = playlistId
        LaunchedEffect(opened, libraryArticleId, fatawaDetail, showPlaylistLibrary, returningToSection) {
            when {
                inFatawaDetail || libraryArticleId != null -> backFocus.requestFocus()
                opened != null -> if (wide) sidebarFocus.requestFocus() else backFocus.requestFocus()
                showPlaylistLibrary -> {
                    searchFocus.requestFocus()
                    returningToSection = false
                }
                returningToSection -> {
                    sidebarFocus.requestFocus()
                    returningToSection = false
                }
            }
        }
        Column(Modifier.fillMaxSize()) {
            DesktopQueueLayout(
                player = player,
                queueOpen = queueOpen,
                onClose = ::closeQueue,
                onFocusChange = { queuePanelFocused = it },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                if (wide) {
                    DesktopSidebar(section, ::selectSection, sidebarFocus)
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                    CompositionLocalProvider(LocalPaneWidth provides maxWidth) {
                        Column(Modifier.fillMaxSize()) {
                            if (!wide && !hasDetail) {
                                CompactDesktopMenu(section, ::selectSection, sidebarFocus)
                            }
                            if (hasDetail) {
                                val backLabel = stringResource(Res.string.back)
                                DesktopTooltip("$backLabel (Esc)") {
                                    TextButton(
                                        onClick = ::goBack,
                                        modifier =
                                            Modifier
                                                // Aligns the arrow with the page column below; the
                                                // button's own 12 dp padding sits in the gutter.
                                                .padding(start = pageInsets().start - 12.dp, top = 12.dp, bottom = 2.dp)
                                                .focusRequester(backFocus)
                                                .pointerHoverIcon(PointerIcon.Hand),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(backLabel, modifier = Modifier.padding(start = 8.dp))
                                    }
                                }
                            }
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                if (opened != null) {
                                    PlaylistWindow(api, opened, player, library)
                                } else if (libraryArticleId != null) {
                                    WrittenFatwaReader(
                                        api = api,
                                        id = libraryArticleId,
                                        library = library,
                                        onOpenTheme = { slug ->
                                            libraryArticles.clear()
                                            fatawa.written = true
                                            fatawa.reset()
                                            fatawa.open(FatawaDestination.Theme(slug))
                                            onSectionChange(DesktopSection.Fatawa)
                                        },
                                        onOpenArticle = { nextId ->
                                            if (libraryArticles.lastOrNull() != nextId) libraryArticles.add(nextId)
                                        },
                                    )
                                } else {
                                    when (section) {
                                        DesktopSection.Browse, DesktopSection.Quran -> {
                                            val browsing = section == DesktopSection.Browse
                                            if (browsing && !showPlaylistLibrary) {
                                                DesktopBrowseHome(
                                                    listState = browseHomeList,
                                                    featured = featured,
                                                    latest = latest,
                                                    player = player,
                                                    library = library,
                                                    checkpoint = checkpoint,
                                                    pendingTrackId = requested?.trackId,
                                                    resumeError =
                                                        playError?.takeIf { it.isResumeShortcut }?.let {
                                                            stringResource(
                                                                it.message,
                                                            )
                                                        },
                                                    historyError =
                                                        playError?.takeUnless { it.isResumeShortcut }?.let {
                                                            stringResource(
                                                                it.message,
                                                            )
                                                        },
                                                    restorePlaylistFocus = restorePlaylistFocus,
                                                    onPlaylistFocusRestored = { restorePlaylistFocus = false },
                                                    onResume = {
                                                        playError = null
                                                        if (player.currentTrack.value?.id == it.trackId) {
                                                            player.togglePlayPause()
                                                        } else {
                                                            pendingTrack = TrackRequest(it.trackId, it.positionMs, isResumeShortcut = true)
                                                        }
                                                    },
                                                    onOpenPlaylists = {
                                                        pendingTrack = null
                                                        playError = null
                                                        browse.search("")
                                                        playlistLibraryVisited = true
                                                        showPlaylistLibrary = true
                                                    },
                                                    onOpenPlaylist = ::openPlaylist,
                                                    onOpenAudio = {
                                                        audio.search("")
                                                        selectSection(DesktopSection.Audio)
                                                    },
                                                    onOpenLibrary = { selectSection(DesktopSection.Library) },
                                                    onPlayAudio = { queue, index ->
                                                        pendingTrack = null
                                                        playError = null
                                                        if (player.currentTrack.value?.id == queue[index].id) {
                                                            player.togglePlayPause()
                                                        } else {
                                                            val position = history.value[queue[index].id.toLong()]?.positionMs ?: 0L
                                                            player.loadQueueFromPosition(queue, index, position)
                                                        }
                                                    },
                                                    onPlayHistory = ::playHistory,
                                                )
                                            } else {
                                                DesktopCatalogue(
                                                    section = section,
                                                    catalogue = if (browsing) browse else quran,
                                                    reciterFilter = reciterFilter,
                                                    onReciterFilterChange = { reciterFilter = it },
                                                    gridState = if (browsing) browseGrid else quranGrid,
                                                    searchFocus = searchFocus,
                                                    onOpenPlaylist = ::openPlaylist,
                                                )
                                            }
                                        }
                                        DesktopSection.Audio -> DesktopAudioScreen(audio, audioList, player, library)
                                        DesktopSection.Fatawa -> DesktopFatawa(api, player, fatawa, library)
                                        DesktopSection.Library ->
                                            DesktopLibraryScreen(
                                                library = library,
                                                activeTrackId = activeTrack?.id,
                                                playing = playing,
                                                pendingTrackId = requested?.trackId,
                                                playError = playError?.let { stringResource(it.message) },
                                                onPlaylist = ::openPlaylist,
                                                onTrack = ::playHistory,
                                                onWrittenFatwa = { id ->
                                                    pendingTrack = null
                                                    libraryArticles.add(id)
                                                },
                                            )
                                        DesktopSection.Settings -> DesktopSettingsScreen(settings)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            activeTrack?.let { track ->
                PlaybackControls(
                    track = track,
                    artwork = track.artworkUrl,
                    player = player,
                    playerFocus = playerFocus,
                    queueButtonFocus = queueButtonFocus,
                    queueOpen = queueOpen,
                    onQueueToggle = { if (queueOpen) closeQueue() else queueOpen = true },
                    onQueueButtonFocusChange = { queueButtonFocused = it },
                )
            }
        }
    }
}

@Composable
private fun DesktopSidebar(
    section: DesktopSection,
    onSelect: (DesktopSection) -> Unit,
    focusRequester: FocusRequester,
) {
    val extended = desktopColors
    Row(Modifier.fillMaxHeight()) {
        Surface(
            modifier = Modifier.width(212.dp).fillMaxHeight(),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(
                    text = stringResource(Res.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DesktopSection.entries.filter { it != DesktopSection.Settings }.forEach { destination ->
                        DestinationButton(
                            destination,
                            section,
                            onSelect,
                            Modifier.fillMaxWidth().then(if (destination == section) Modifier.focusRequester(focusRequester) else Modifier),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = extended.sidebarDivider)
                    DestinationButton(
                        DesktopSection.Settings,
                        section,
                        onSelect,
                        Modifier.fillMaxWidth().then(
                            if (section == DesktopSection.Settings) {
                                Modifier.focusRequester(focusRequester)
                            } else {
                                Modifier
                            },
                        ),
                    )
                }
            }
        }
        Box(Modifier.fillMaxHeight().width(1.dp).background(extended.sidebarDivider))
    }
}

@Composable
private fun DestinationButton(
    destination: DesktopSection,
    section: DesktopSection,
    onSelect: (DesktopSection) -> Unit,
    modifier: Modifier,
) {
    val selected = destination == section
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val background =
        when {
            selected -> colors.primary
            hovered -> colors.onSurface.copy(alpha = 0.06f)
            else -> Color.Transparent
        }
    val contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant
    val focusColor = if (selected) colors.onPrimary else colors.primary
    Row(
        modifier =
            modifier
                .clip(shape)
                .background(background)
                .border(if (focused) 2.dp else 0.dp, if (focused) focusColor else Color.Transparent, shape)
                .hoverable(interactionSource)
                .pointerHoverIcon(PointerIcon.Hand)
                .onFocusVisibleChanged { focused = it }
                .semantics { this.selected = selected }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = { onSelect(destination) },
                ).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (selected) destination.selectedIcon() else destination.unselectedIcon(),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(destination.label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CompactDesktopMenu(
    section: DesktopSection,
    select: (DesktopSection) -> Unit,
    focusRequester: FocusRequester,
) {
    var expanded by remember { mutableStateOf(false) }
    var triggerFocused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    Surface(color = colors.surfaceVariant) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.app_name),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
                Box {
                    Surface(
                        onClick = { expanded = true },
                        modifier =
                            Modifier
                                .heightIn(min = 36.dp)
                                .focusRequester(focusRequester)
                                .onFocusVisibleChanged { triggerFocused = it }
                                .pointerHoverIcon(PointerIcon.Hand),
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surface,
                        border =
                            BorderStroke(
                                if (triggerFocused) 2.dp else 1.dp,
                                if (triggerFocused) colors.primary else extended.cardBorder,
                            ),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = section.selectedIcon(),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(section.label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = colors.onSurfaceVariant)
                        }
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        containerColor = colors.surface,
                        border = BorderStroke(1.dp, extended.cardBorder),
                    ) {
                        DesktopSection.entries.forEach { destination ->
                            val active = section == destination
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(destination.label),
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (active) destination.selectedIcon() else destination.unselectedIcon(),
                                        contentDescription = null,
                                        tint = if (active) colors.primary else colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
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
                                    select(destination)
                                },
                                modifier = Modifier.semantics { selected = active },
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = extended.sidebarDivider)
        }
    }
}

private data class TrackRequest(
    val trackId: Int,
    val positionMs: Long,
    val isResumeShortcut: Boolean = false,
)

private data class TrackRequestError(
    val message: StringResource,
    val isResumeShortcut: Boolean,
)

private suspend fun IslamSenegalApi.fetchDesktopReciters(pageNumber: Int) =
    fetchQuranReciters(pageNumber).let { page ->
        PaginatedResponse(
            items =
                page.items.mapNotNull { playlist ->
                    val id = playlist.id?.takeIf { it > 0 } ?: return@mapNotNull null
                    val title =
                        playlist.title?.takeIf { it.isNotBlank() }
                            ?: playlist.name?.takeIf { it.isNotBlank() }
                            ?: return@mapNotNull null
                    PlaylistSummary(id, title, playlist.coverUrl, playlist.trackCount ?: 0, playlist.duration?.toLong())
                },
            totalPages = page.totalPages,
            currentPage = page.currentPage,
            totalItems = page.totalItems,
        )
    }

private fun PaginatedResponse<AudioTrack>.playableAudio() = copy(items = items.filter { it.id != null && !it.audioUrl.isNullOrBlank() })

internal suspend fun <T : Any> catalogueRequest(load: suspend () -> T): T =
    withTimeoutOrNull(12_000) { load() } ?: throw SocketTimeoutException()

@Composable
internal fun catalogueErrorMessage(error: Throwable): String =
    stringResource(if (error is IOException) Res.string.error_network else Res.string.error_server)

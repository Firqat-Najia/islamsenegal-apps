package com.islamsenegal.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.WrittenFatwa
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.data.repository.WrittenFatwaFavoriteRepository
import com.islamsenegal.db.FavoritePlaylist
import com.islamsenegal.db.FavoriteTrack
import com.islamsenegal.db.IslamSenegalDatabase
import com.islamsenegal.db.ListeningHistory
import com.islamsenegal.desktop.resources.desktop_no_saved_items
import com.islamsenegal.desktop.resources.desktop_storage_unavailable
import com.islamsenegal.desktop.resources.desktop_undo
import com.islamsenegal.history.ListeningHistoryRepository
import com.islamsenegal.history.listeningHistoryEntry
import com.islamsenegal.player.PlaybackObservation
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.add_to_favorites
import com.islamsenegal.shared.favorite_playlists
import com.islamsenegal.shared.favorite_tracks
import com.islamsenegal.shared.favorites
import com.islamsenegal.shared.history_empty
import com.islamsenegal.shared.recently_listened
import com.islamsenegal.shared.remove_favorite
import com.islamsenegal.shared.remove_from_favorites
import com.islamsenegal.shared.tab_library
import com.islamsenegal.shared.written_favorites
import com.islamsenegal.shared.written_favorites_empty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import com.islamsenegal.desktop.resources.Res as DesktopRes

internal class DesktopLibrary private constructor(
    private val driver: SqlDriver,
    val persistent: Boolean,
) : AutoCloseable {
    private val database = IslamSenegalDatabase(driver)
    private val favorites = FavoriteRepository(database)
    private val writtenFavorites = WrittenFatwaFavoriteRepository(database)
    val history = ListeningHistoryRepository(database)
    val favoriteIds = favorites.getAllFavoriteIds()
    val tracks = favorites.getAllFavorites()
    val playlists = favorites.getFavoritePlaylists()
    val writtenFatawa = writtenFavorites.observe()
    val recentlyListened = history.observe()
    private val favoriteWrites = Dispatchers.IO.limitedParallelism(1)
    private var lastSample: PlaybackObservation? = null
    private var nextProgressWrite = 0L

    suspend fun toggleTrack(track: AudioTrack) = withContext(favoriteWrites) { favorites.toggleFavorite(track) }

    suspend fun removeTrack(id: Int) = withContext(favoriteWrites) { favorites.removeFavorite(id) }

    suspend fun restoreTrack(entry: FavoriteTrack) =
        withContext(favoriteWrites) {
            database.islamSenegalQueries.insert(
                id = entry.id,
                title = entry.title,
                description = entry.description,
                imageUrl = entry.imageUrl,
                audioUrl = entry.audioUrl,
                sdAudioUrl = entry.sdAudioUrl,
                duration = entry.duration,
                authorName = entry.authorName,
                authorPhoto = entry.authorPhoto,
                categoryName = entry.categoryName,
                createdAt = entry.createdAt,
            )
        }

    suspend fun togglePlaylist(
        id: Int,
        title: String,
        artwork: String?,
    ) = withContext(favoriteWrites) { favorites.toggleFavoritePlaylist(id, title, artwork) }

    suspend fun removePlaylist(id: Int) = withContext(favoriteWrites) { favorites.removeFavoritePlaylist(id) }

    suspend fun restorePlaylist(entry: FavoritePlaylist) =
        withContext(favoriteWrites) {
            database.islamSenegalQueries.insertFavoritePlaylist(entry.id, entry.title, entry.coverUrl)
        }

    fun savedPlaylist(id: Int) = favorites.isFavoritePlaylist(id)

    fun isWrittenFavorite(id: Int) = writtenFavorites.isFavorite(id)

    suspend fun savedWrittenFatwa(id: Int): WrittenFatwa? = writtenFavorites.saved(id)

    suspend fun toggleWrittenFatwa(fatwa: WrittenFatwa) = writtenFavorites.toggle(fatwa)

    suspend fun removeWrittenFatwa(id: Int) = writtenFavorites.remove(id)

    suspend fun refreshWrittenFatwa(fatwa: WrittenFatwa) = writtenFavorites.refresh(fatwa)

    suspend fun restoreWrittenFatwa(fatwa: WrittenFatwa) =
        withContext(Dispatchers.IO) {
            val queries = database.islamSenegalQueries
            queries.transaction {
                if (!queries.isWrittenFavorite(fatwa.id.toLong()).executeAsOne()) {
                    queries.insertWrittenFavorite(
                        fatwa.id.toLong(),
                        fatwa.title,
                        fatwa.theme.name,
                        fatwa.theme.slug,
                        fatwa.question,
                        fatwa.answer,
                        fatwa.reference,
                    )
                }
            }
        }

    fun observeProgress(sample: PlaybackObservation) {
        val previous = lastSample
        if (previous != null && previous.occurrence != sample.occurrence) {
            save(previous)
            nextProgressWrite = 0
            lastSample = null
        }
        if (lastSample == null && !sample.playing) return
        lastSample = sample
        val now = System.nanoTime()
        if (sample.completed ||
            sample.discontinuity ||
            (previous?.playing == true && !sample.playing) ||
            (sample.playing && (nextProgressWrite == 0L || now - nextProgressWrite >= 0L))
        ) {
            save(sample)
            nextProgressWrite = now + TimeUnit.SECONDS.toNanos(10)
        }
    }

    private fun save(sample: PlaybackObservation) {
        if (sample.durationMs > 0) {
            history.savePosition(sample.track.id, if (sample.completed) 0 else sample.positionMs, sample.durationMs)
        }
    }

    override fun close() {
        runBlocking(favoriteWrites) {
            try {
                lastSample?.let(::save)
            } finally {
                driver.close()
            }
        }
    }

    companion object {
        internal fun open(directory: Path = desktopDataDirectory()): DesktopLibrary {
            val driver =
                runCatching {
                    val file = Files.createDirectories(directory).resolve("library.sqlite").toAbsolutePath()
                    JdbcSqliteDriver(url = "jdbc:sqlite:$file", schema = IslamSenegalDatabase.Schema)
                }.getOrNull()
            return DesktopLibrary(
                driver ?: JdbcSqliteDriver(url = JdbcSqliteDriver.IN_MEMORY, schema = IslamSenegalDatabase.Schema),
                persistent = driver != null,
            )
        }
    }
}

private fun desktopDataDirectory(): Path {
    System.getenv("ISLAMSENEGAL_DESKTOP_DATA_DIR")?.takeIf(String::isNotBlank)?.let { return Path.of(it) }
    val home = Path.of(System.getProperty("user.home"))
    val os = System.getProperty("os.name").lowercase()
    return when {
        os.startsWith("mac") -> home.resolve("Library/Application Support/Islam Senegal")
        os.startsWith(
            "windows",
        ) -> Path.of(System.getenv("LOCALAPPDATA") ?: home.resolve("AppData/Local").toString()).resolve("Islam Senegal")
        else ->
            Path
                .of(
                    System.getenv("XDG_DATA_HOME")?.takeIf(String::isNotBlank) ?: home.resolve(".local/share").toString(),
                ).resolve("islamsenegal")
    }
}

@Composable
internal fun DesktopLibraryScreen(
    library: DesktopLibrary,
    activeTrackId: Int?,
    playing: Boolean,
    pendingTrackId: Int?,
    playError: String?,
    onPlaylist: (Int) -> Unit,
    onTrack: (Int, Long) -> Unit,
    onWrittenFatwa: (Int) -> Unit,
) {
    val history by library.recentlyListened.collectAsState(emptyList())
    val tracks by library.tracks.collectAsState(emptyList())
    val playlists by library.playlists.collectAsState(emptyList())
    val writtenFatawa by library.writtenFatawa.collectAsState(emptyList())
    var section by remember { mutableStateOf(LibrarySection.History) }
    var favoriteSection by remember { mutableStateOf(LibrarySection.Tracks) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val removedMessage = stringResource(Res.string.remove_favorite)
    val undoLabel = stringResource(DesktopRes.string.desktop_undo)

    fun showUndo(onUndo: suspend () -> Unit) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result =
                snackbarHostState.showSnackbar(
                    message = removedMessage,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    val sectionLabels =
        mapOf(
            LibrarySection.History to stringResource(Res.string.recently_listened),
            LibrarySection.Tracks to stringResource(Res.string.favorite_tracks),
            LibrarySection.Playlists to stringResource(Res.string.favorite_playlists),
            LibrarySection.WrittenFatawa to stringResource(Res.string.written_favorites),
        )
    Box(Modifier.fillMaxSize()) {
        DesktopList {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DesktopHeading(stringResource(Res.string.tab_library))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        DesktopSegmentedRow {
                            SectionChoice(sectionLabels.getValue(LibrarySection.History), section == LibrarySection.History) {
                                section = LibrarySection.History
                            }
                            SectionChoice(stringResource(Res.string.favorites), section != LibrarySection.History) {
                                section = favoriteSection
                            }
                        }
                    }
                    if (section != LibrarySection.History) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            DesktopSegmentedRow {
                                LibrarySection.entries.drop(1).forEach { choice ->
                                    SectionChoice(sectionLabels.getValue(choice), section == choice) {
                                        favoriteSection = choice
                                        section = choice
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!library.persistent) item { DesktopEmpty(stringResource(DesktopRes.string.desktop_storage_unavailable)) }
            if (playError != null) {
                item {
                    val colors = MaterialTheme.colorScheme
                    Surface(
                        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = playError,
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            color = colors.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            if (section == LibrarySection.History) {
                if (history.isEmpty()) item { DesktopEmpty(stringResource(Res.string.history_empty)) }
                items(history, key = { "history-${it.trackId}" }) { entry ->
                    DesktopHistoryRow(entry, activeTrackId, playing, pendingTrackId, onTrack)
                }
            }
            if (section == LibrarySection.Tracks) {
                if (tracks.isEmpty()) item { DesktopEmpty(stringResource(DesktopRes.string.desktop_no_saved_items)) }
                items(tracks, key = { "saved-track-${it.id}" }) { entry ->
                    val id = entry.id.toInt()
                    val active = activeTrackId == id
                    val checkpoint = listeningHistoryEntry(id)
                    LibraryRow(
                        title = entry.title.orEmpty(),
                        subtitle = entry.authorName,
                        artwork = entry.imageUrl,
                        active = active,
                        playing = playing,
                        isAudio = true,
                        listeningEntry = checkpoint,
                        loading = pendingTrackId == id,
                        enabled = pendingTrackId == null,
                        onOpen = { onTrack(id, checkpoint?.positionMs ?: 0L) },
                    ) {
                        FavoriteButton(true) {
                            scope.launch {
                                library.removeTrack(id)
                                showUndo { library.restoreTrack(entry) }
                            }
                        }
                    }
                }
            }
            if (section == LibrarySection.Playlists) {
                if (playlists.isEmpty()) item { DesktopEmpty(stringResource(DesktopRes.string.desktop_no_saved_items)) }
                items(playlists, key = { "saved-playlist-${it.id}" }) { entry ->
                    LibraryRow(
                        title = entry.title,
                        subtitle = null,
                        artwork = entry.coverUrl,
                        active = false,
                        playing = false,
                        isAudio = false,
                        onOpen = { onPlaylist(entry.id.toInt()) },
                    ) {
                        FavoriteButton(true) {
                            scope.launch {
                                library.removePlaylist(entry.id.toInt())
                                showUndo { library.restorePlaylist(entry) }
                            }
                        }
                    }
                }
            }
            if (section == LibrarySection.WrittenFatawa) {
                if (writtenFatawa.isEmpty()) item { DesktopEmpty(stringResource(Res.string.written_favorites_empty)) }
                items(writtenFatawa, key = { "saved-fatwa-${it.id}" }) { entry ->
                    LibraryWrittenRow(
                        title = entry.title,
                        themeName = entry.theme.name,
                        onOpen = { onWrittenFatwa(entry.id) },
                        onRemove = {
                            scope.launch {
                                val savedCopy = library.savedWrittenFatwa(entry.id)
                                library.removeWrittenFatwa(entry.id)
                                if (savedCopy != null) {
                                    showUndo { library.restoreWrittenFatwa(savedCopy) }
                                }
                            }
                        },
                    )
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        ) { data ->
            val colors = MaterialTheme.colorScheme
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(12.dp),
                containerColor = colors.inverseSurface,
                contentColor = colors.inverseOnSurface,
                actionColor = colors.inversePrimary,
            )
        }
    }
}

private enum class LibrarySection { History, Tracks, Playlists, WrittenFatawa }

@Composable
internal fun FavoriteButton(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val label = stringResource(if (selected) Res.string.remove_from_favorites else Res.string.add_to_favorites)
    DesktopTooltip(label) {
        IconButton(onClick = onClick, modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)) {
            Icon(
                imageVector = if (selected) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = label,
                tint = if (selected) extended.goldAccent else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LibraryWrittenRow(
    title: String,
    themeName: String,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val borderColor =
        when {
            focused -> colors.primary
            hovered -> colors.primary.copy(alpha = 0.4f)
            else -> extended.cardBorder
        }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (hovered) extended.hoverSurface else colors.surface,
        border = BorderStroke(if (focused) 2.dp else 1.dp, borderColor),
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
                            onClick = onOpen,
                        ).padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (themeName.isNotBlank()) {
                        Text(
                            text = themeName,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (hovered) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            FavoriteButton(true, onRemove)
        }
    }
}

@Composable
internal fun DesktopHistoryRow(
    entry: ListeningHistory,
    activeTrackId: Int?,
    playing: Boolean,
    pendingTrackId: Int?,
    onTrack: (Int, Long) -> Unit,
) {
    val position = entry.positionMs.takeIf { it > 0 }?.let { localizedDuration(it) }
    val id = entry.trackId.toInt()
    LibraryRow(
        title = entry.title,
        subtitle = listOfNotNull(entry.speaker.takeIf(String::isNotBlank), position).joinToString(" · "),
        artwork = entry.artworkUrl,
        active = activeTrackId == id,
        playing = playing,
        isAudio = true,
        progress = entry.resumeProgress(),
        loading = pendingTrackId == id,
        enabled = pendingTrackId == null,
        onOpen = { onTrack(id, entry.positionMs) },
    )
}

private fun ListeningHistory.resumeProgress(): Float? =
    if (positionMs > 0 && durationMs > 0) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        null
    }

@Composable
private fun LibraryRow(
    title: String,
    subtitle: String?,
    artwork: String?,
    active: Boolean,
    playing: Boolean,
    isAudio: Boolean,
    progress: Float? = null,
    listeningEntry: ListeningHistory? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
    onOpen: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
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
            hovered -> colors.primary.copy(alpha = 0.4f)
            else -> extended.cardBorder
        }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (focused) 2.dp else 1.dp, borderColor),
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
                            enabled = enabled,
                            role = Role.Button,
                            onClick = onOpen,
                        ).padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(artwork, Modifier.size(42.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    subtitle?.takeIf(String::isNotBlank)?.let {
                        Text(
                            text = it,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    listeningEntry?.let { DesktopListeningStatus(it) }
                    if (progress != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(
                                Modifier
                                    .padding(top = 4.dp)
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(colors.outlineVariant)
                                    .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) },
                            ) {
                                Box(Modifier.fillMaxWidth(progress).height(3.dp).background(colors.primary))
                            }
                        }
                    }
                }
                if (isAudio) {
                    when {
                        loading ->
                            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            }
                        active ->
                            Box(
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (playing) DesktopIcons.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        else ->
                            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = if (hovered) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = if (hovered) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

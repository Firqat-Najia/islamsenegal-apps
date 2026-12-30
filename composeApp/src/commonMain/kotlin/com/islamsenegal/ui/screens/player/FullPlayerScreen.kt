package com.islamsenegal.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.webAddress
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.links.TrackShareFormatter
import com.islamsenegal.platform.ShareHandler
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.PlayerState
import com.islamsenegal.player.RepeatMode
import com.islamsenegal.player.formatPlaybackSpeed
import com.islamsenegal.player.nextPlaybackSpeed
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.add_to_favorites
import com.islamsenegal.shared.available_offline
import com.islamsenegal.shared.back_30_seconds
import com.islamsenegal.shared.collapse_player
import com.islamsenegal.shared.download
import com.islamsenegal.shared.downloading
import com.islamsenegal.shared.forward_30_seconds
import com.islamsenegal.shared.now_playing_full
import com.islamsenegal.shared.pause
import com.islamsenegal.shared.play
import com.islamsenegal.shared.playback_speed
import com.islamsenegal.shared.player_error
import com.islamsenegal.shared.player_up_next
import com.islamsenegal.shared.remove_download
import com.islamsenegal.shared.remove_from_favorites
import com.islamsenegal.shared.repeat_all
import com.islamsenegal.shared.repeat_off
import com.islamsenegal.shared.repeat_one
import com.islamsenegal.shared.retry_text
import com.islamsenegal.shared.share
import com.islamsenegal.shared.skip_next
import com.islamsenegal.shared.skip_previous
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.app.GreenDark
import com.islamsenegal.ui.app.GreenPrimary
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.player.PlayerTrackTransition
import com.islamsenegal.ui.components.player.playerTrackNavigation
import com.islamsenegal.ui.util.formatDuration
import com.islamsenegal.ui.util.localizedDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerScreen(
    onCollapse: () -> Unit,
    playerController: AudioPlayerController = koinInject(),
    downloadRepository: DownloadRepository = koinInject(),
    favoriteRepository: FavoriteRepository = koinInject(),
    shareHandler: ShareHandler = koinInject(),
    shareFormatter: TrackShareFormatter = koinInject(),
) {
    val currentTrack by playerController.currentTrack.collectAsState()
    val navigation = playerTrackNavigation(playerController)
    val isPlaying by playerController.isPlaying.collectAsState()
    val progressMs by playerController.progressMs.collectAsState()
    val durationMs by playerController.durationMs.collectAsState()
    val repeatMode by playerController.repeatMode.collectAsState()
    val playbackSpeed by playerController.playbackSpeed.collectAsState()
    val failed = playerController.playerState.collectAsState().value == PlayerState.ERROR
    val activeDownloads by downloadRepository.activeDownloads.collectAsState()
    val downloadedIds by downloadRepository.downloadedIds.collectAsState()
    val favoriteIds by favoriteRepository.getAllFavoriteIds().collectAsState(initial = emptySet())
    val ratingController = LocalRatingController.current
    val scope = rememberCoroutineScope()
    val extended = AppTheme.extendedColors
    val contentPadding = Modifier.padding(horizontal = 32.dp)
    val titleStyle = MaterialTheme.typography.headlineSmall
    val artistStyle = MaterialTheme.typography.bodyMedium
    val metadataHeight = with(LocalDensity.current) { titleStyle.lineHeight.toDp() * 2 + artistStyle.lineHeight.toDp() } + 6.dp
    var scrubberPressed by remember { mutableStateOf(false) }
    val hasQueue = navigation.queue.size > 1
    var showQueue by remember(hasQueue) { mutableStateOf(false) }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors =
                            listOf(
                                extended.gradientStart,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                                extended.gradientEnd,
                            ),
                    ),
                ),
    ) {
        Column(
            // The sheet only insets vertically; keep clear of a side navigation bar in landscape.
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header
            Spacer(Modifier.height(12.dp))

            // Drag handle
            Box(
                modifier =
                    Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(extended.iconMuted.copy(alpha = 0.3f)),
            )

            Spacer(Modifier.height(4.dp))

            // Top bar
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onCollapse) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.collapse_player),
                        modifier = Modifier.size(28.dp),
                        tint = extended.textSecondary,
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(Res.string.now_playing_full),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = extended.textSecondary,
                )
                Spacer(Modifier.weight(1f))
                if (hasQueue) {
                    IconButton(onClick = { showQueue = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = stringResource(Res.string.player_up_next),
                            tint = extended.textSecondary,
                        )
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            // Scrollable content
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // Landscape sheets put the artwork beside the controls so play stays on the first screen.
                val sideBySide = maxWidth > maxHeight
                // Phone landscape: tighter spacing keeps the transport controls in view.
                val shortSheet = maxHeight < 480.dp
                val sectionGap = if (shortSheet) 12.dp else 32.dp
                // Seven controls in one row need about 384dp; on short sheets the artwork gives way to fit them.
                val foldRoom = if (sideBySide) maxWidth - 96.dp - 384.dp else maxWidth - 64.dp - 384.dp
                val foldControls = shortSheet && foldRoom >= if (sideBySide) 96.dp else 0.dp
                val artworkSize =
                    if (sideBySide) {
                        minOf(maxHeight - 32.dp, maxWidth * 0.4f).let { if (foldControls) minOf(it, foldRoom) else it }
                    } else {
                        minOf((maxWidth - 64.dp) * 0.85f, maxHeight * 0.4f)
                    }
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PlayerTrackTransition(
                        controller = playerController,
                        track = currentTrack,
                        navigation = navigation,
                        modifier = Modifier.fillMaxWidth(),
                        swipeEnabled = !scrubberPressed,
                    ) { track, active ->
                        val trackId = track?.id ?: 0
                        val isFavorite = trackId in favoriteIds
                        val currentDownloadState =
                            activeDownloads[trackId]
                                ?: if (trackId in downloadedIds) {
                                    DownloadState.Completed
                                } else {
                                    DownloadState.Idle
                                }

                        var isSeeking by remember { mutableStateOf(false) }
                        var seekPosition by remember { mutableFloatStateOf(0f) }

                        val pageProgressMs = if (active) progressMs else 0L
                        val pageDurationMs = if (active && durationMs > 0L) durationMs else track?.durationMs ?: 0L
                        val progress = if (pageDurationMs > 0) pageProgressMs.toFloat() / pageDurationMs.toFloat() else 0f
                        val displayProgress = if (isSeeking) seekPosition else progress.coerceIn(0f, 1f)

                        val artwork: @Composable (Modifier) -> Unit = { modifier ->
                            // Artwork with layered shadow
                            Box(
                                modifier =
                                    modifier
                                        .aspectRatio(1f)
                                        .shadow(
                                            elevation = 24.dp,
                                            shape = RoundedCornerShape(24.dp),
                                            ambientColor = GreenDark.copy(alpha = 0.3f),
                                            spotColor = GreenDark.copy(alpha = 0.2f),
                                        ).clip(RoundedCornerShape(24.dp))
                                        .background(extended.tealSurface),
                            ) {
                                track?.artworkUrl?.let(::webAddress)?.let { url ->
                                    AsyncImage(
                                        model = url,
                                        contentDescription = track.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                            }
                        }

                        val details: @Composable ColumnScope.() -> Unit = {
                            Column(
                                modifier = Modifier.fillMaxWidth().heightIn(min = metadataHeight),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                // Track title
                                Text(
                                    text = track?.title ?: "",
                                    style = titleStyle,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                Spacer(Modifier.height(6.dp))

                                val subtitle =
                                    if (failed && active) {
                                        stringResource(Res.string.player_error)
                                    } else {
                                        track?.artist.orEmpty()
                                    }
                                Text(
                                    text = subtitle,
                                    style = artistStyle,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Spacer(Modifier.height(sectionGap))

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                // Seek bar
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Slider(
                                        value = displayProgress.coerceIn(0f, 1f),
                                        enabled = active && pageDurationMs > 0L,
                                        onValueChange = {
                                            isSeeking = true
                                            seekPosition = it
                                        },
                                        onValueChangeFinished = {
                                            playerController.seekTo((seekPosition * pageDurationMs).toLong())
                                            isSeeking = false
                                        },
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .pointerInput(active) {
                                                    if (!active) return@pointerInput
                                                    awaitEachGesture {
                                                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                                        scrubberPressed = true
                                                        try {
                                                            do {
                                                                val event = awaitPointerEvent(PointerEventPass.Final)
                                                            } while (event.changes.any { it.pressed })
                                                        } finally {
                                                            scrubberPressed = false
                                                        }
                                                    }
                                                },
                                        // Thin track and small round thumb; the M3 default (16dp track, bar thumb) is too heavy here.
                                        thumb = {
                                            Box(
                                                Modifier
                                                    .size(if (isSeeking) 18.dp else 14.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                            )
                                        },
                                        track = { sliderState ->
                                            Box(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(extended.tealMuted.copy(alpha = 0.35f)),
                                            ) {
                                                Box(
                                                    Modifier
                                                        .fillMaxWidth(sliderState.value)
                                                        .fillMaxHeight()
                                                        .background(MaterialTheme.colorScheme.primary),
                                                )
                                            }
                                        },
                                    )

                                    // Time labels
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        val displayMs = if (isSeeking) (seekPosition * pageDurationMs).toLong() else pageProgressMs
                                        Text(
                                            text = localizedDigits(formatDuration(displayMs)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.textSecondary,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = localizedDigits(formatDuration(pageDurationMs)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.textSecondary,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(sectionGap * 0.6f))

                            val repeatButton: @Composable () -> Unit = {
                                IconButton(
                                    enabled = active,
                                    onClick = {
                                        val nextMode =
                                            when (repeatMode) {
                                                RepeatMode.OFF -> RepeatMode.ALL
                                                RepeatMode.ALL -> RepeatMode.ONE
                                                RepeatMode.ONE -> RepeatMode.OFF
                                            }
                                        playerController.setRepeatMode(nextMode)
                                    },
                                    modifier = Modifier.size(48.dp),
                                    colors =
                                        IconButtonDefaults.iconButtonColors(
                                            containerColor =
                                                if (repeatMode == RepeatMode.OFF) {
                                                    Color.Transparent
                                                } else {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                },
                                        ),
                                ) {
                                    Icon(
                                        imageVector =
                                            when (repeatMode) {
                                                RepeatMode.ONE -> Icons.Default.RepeatOne
                                                else -> Icons.Default.Repeat
                                            },
                                        contentDescription =
                                            stringResource(
                                                when (repeatMode) {
                                                    RepeatMode.OFF -> Res.string.repeat_off
                                                    RepeatMode.ONE -> Res.string.repeat_one
                                                    RepeatMode.ALL -> Res.string.repeat_all
                                                },
                                            ),
                                        modifier = Modifier.size(22.dp),
                                        tint =
                                            when (repeatMode) {
                                                RepeatMode.OFF -> extended.iconMuted
                                                else -> MaterialTheme.colorScheme.primary
                                            },
                                    )
                                }
                            }
                            val speedButton: @Composable () -> Unit = {
                                val speedDescription = stringResource(Res.string.playback_speed)
                                val speedValue = localizedDigits(formatPlaybackSpeed(playbackSpeed))
                                TextButton(
                                    enabled = active,
                                    onClick = {
                                        playerController.setPlaybackSpeed(
                                            nextPlaybackSpeed(playerController.playbackSpeed.value),
                                        )
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier =
                                        Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp).semantics {
                                            contentDescription = speedDescription
                                            stateDescription = speedValue
                                        },
                                ) {
                                    Text(
                                        text = speedValue,
                                        modifier = Modifier.clearAndSetSemantics {},
                                        color = extended.textSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }

                            // Short sheets fold repeat and speed into the transport row when it fits.
                            if (!foldControls) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    repeatButton()
                                    speedButton()
                                }

                                Spacer(Modifier.height(8.dp))
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                // Transport controls
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (foldControls) repeatButton()
                                    // Skip Previous
                                    IconButton(
                                        enabled = active,
                                        onClick = { playerController.skipToPrevious() },
                                        modifier = Modifier.size(56.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipPrevious,
                                            contentDescription = stringResource(Res.string.skip_previous),
                                            modifier = Modifier.size(36.dp),
                                            tint = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }

                                    // Back 30 seconds
                                    IconButton(
                                        enabled = active,
                                        onClick = { playerController.seekBack() },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Replay30,
                                            contentDescription = stringResource(Res.string.back_30_seconds),
                                            modifier = Modifier.size(32.dp),
                                            tint = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }

                                    // Play/Pause - primary green circle
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(72.dp)
                                                .shadow(
                                                    elevation = 8.dp,
                                                    shape = CircleShape,
                                                    ambientColor = GreenPrimary.copy(alpha = 0.3f),
                                                ).clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IconButton(
                                            enabled = active,
                                            onClick = { playerController.togglePlayPause() },
                                            modifier = Modifier.size(72.dp),
                                            colors =
                                                IconButtonDefaults.iconButtonColors(
                                                    contentColor = Color.White,
                                                    disabledContentColor = Color.White,
                                                ),
                                        ) {
                                            Icon(
                                                imageVector =
                                                    when {
                                                        active && failed -> Icons.Default.Refresh
                                                        isPlaying -> Icons.Default.Pause
                                                        else -> Icons.Default.PlayArrow
                                                    },
                                                contentDescription =
                                                    stringResource(
                                                        when {
                                                            active && failed -> Res.string.retry_text
                                                            isPlaying -> Res.string.pause
                                                            else -> Res.string.play
                                                        },
                                                    ),
                                                modifier = Modifier.size(40.dp),
                                            )
                                        }
                                    }

                                    // Forward 30 seconds
                                    IconButton(
                                        enabled = active,
                                        onClick = { playerController.seekForward() },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Forward30,
                                            contentDescription = stringResource(Res.string.forward_30_seconds),
                                            modifier = Modifier.size(32.dp),
                                            tint = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }

                                    // Skip Next
                                    IconButton(
                                        enabled = active,
                                        onClick = { playerController.skipToNext() },
                                        modifier = Modifier.size(56.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipNext,
                                            contentDescription = stringResource(Res.string.skip_next),
                                            modifier = Modifier.size(36.dp),
                                            tint = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                    if (foldControls) speedButton()
                                }
                            }

                            Spacer(Modifier.height(sectionGap * 0.75f))

                            // Action row: Favorite, Download, Share
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(extended.cardBackground.copy(alpha = 0.6f))
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                            ) {
                                // Favorite
                                ActionButton(
                                    enabled = active,
                                    modifier = Modifier.weight(1f),
                                    icon = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    label =
                                        stringResource(
                                            if (isFavorite) Res.string.remove_from_favorites else Res.string.add_to_favorites,
                                        ),
                                    tint = if (isFavorite) extended.accentOrange else extended.textSecondary,
                                    onClick = {
                                        if (track != null) {
                                            val audioTrack =
                                                AudioTrack(
                                                    id = track.id,
                                                    title = track.title,
                                                    audioUrl = track.audioUrl,
                                                    sdAudioUrl = track.sdAudioUrl,
                                                    imageUrl = track.artworkUrl,
                                                    duration = track.durationMs.toInt(),
                                                    description = track.description,
                                                )
                                            scope.launch(Dispatchers.IO) {
                                                favoriteRepository.toggleFavorite(audioTrack)
                                            }
                                            if (!isFavorite) {
                                                ratingController.onFavoriteAdded()
                                            }
                                        }
                                    },
                                )

                                // Download
                                if (currentDownloadState is DownloadState.Downloading) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(
                                                progress = { currentDownloadState.progress },
                                                modifier = Modifier.size(28.dp),
                                                strokeWidth = 2.5.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Text(
                                            text = stringResource(Res.string.downloading),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                } else {
                                    val downloaded = currentDownloadState is DownloadState.Completed
                                    ActionButton(
                                        enabled = active,
                                        modifier = Modifier.weight(1f),
                                        icon = if (downloaded) Icons.Filled.CheckCircle else Icons.Outlined.DownloadForOffline,
                                        label =
                                            stringResource(
                                                if (downloaded) Res.string.available_offline else Res.string.download,
                                            ),
                                        onClickLabel = if (downloaded) stringResource(Res.string.remove_download) else null,
                                        tint =
                                            if (downloaded) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                extended.textSecondary
                                            },
                                        onClick = {
                                            if (track != null) {
                                                when (currentDownloadState) {
                                                    is DownloadState.Completed -> {
                                                        downloadRepository.deleteDownload(trackId)
                                                    }
                                                    is DownloadState.Idle, is DownloadState.Failed -> {
                                                        val audioTrack =
                                                            AudioTrack(
                                                                id = track.id,
                                                                title = track.title,
                                                                audioUrl = track.audioUrl.ifEmpty { null },
                                                                sdAudioUrl = track.sdAudioUrl,
                                                                imageUrl = track.artworkUrl,
                                                                duration = track.durationMs.toInt(),
                                                                description = track.description,
                                                            )
                                                        downloadRepository.downloadTrack(audioTrack)
                                                    }
                                                    else -> {}
                                                }
                                            }
                                        },
                                    )
                                }

                                // Share
                                ActionButton(
                                    enabled = active,
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.Share,
                                    label = stringResource(Res.string.share),
                                    tint = extended.textSecondary,
                                    onClick = {
                                        if (track != null) {
                                            scope.launch {
                                                shareHandler.share(track.title, shareFormatter.format(track))
                                            }
                                        }
                                    },
                                )
                            }

                            track?.description?.let { description ->
                                Spacer(Modifier.height(16.dp))
                                TrackAbout(description, enabled = active)
                            }

                            Spacer(Modifier.height(32.dp))
                        }

                        if (sideBySide) {
                            Row(
                                modifier = contentPadding.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(32.dp),
                                verticalAlignment = if (shortSheet) Alignment.Top else Alignment.CenterVertically,
                            ) {
                                artwork(Modifier.size(artworkSize))
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, content = details)
                            }
                        } else {
                            Column(
                                modifier = contentPadding.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                artwork(Modifier.size(artworkSize))
                                Spacer(Modifier.height(32.dp))
                                details()
                            }
                        }
                    }
                }
            }
        }
    }
    if (showQueue) {
        PlayerQueueSheet(playerController, onClose = { showQueue = false })
    }
}

@Composable
private fun ActionButton(
    enabled: Boolean,
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClickLabel: String? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier =
                Modifier.size(48.dp).semantics {
                    if (onClickLabel != null) onClick(label = onClickLabel, action = null)
                },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(24.dp),
                tint = tint,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 4.dp).clearAndSetSemantics {},
            textAlign = TextAlign.Center,
        )
    }
}

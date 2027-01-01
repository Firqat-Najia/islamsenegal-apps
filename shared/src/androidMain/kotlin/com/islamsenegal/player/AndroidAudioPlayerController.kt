package com.islamsenegal.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.islamsenegal.data.models.webAddress
import com.islamsenegal.platform.AnalyticsTracker
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.PrefsKeys
import com.islamsenegal.platform.playbackNetworkType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AndroidAudioPlayerController(
    private val context: Context,
    private val preferences: AppPreferences,
    private val qualitySettings: AudioQualitySettings,
    analytics: AnalyticsTracker,
    private val findDownload: (Int) -> String?,
    private val findResumePosition: (Int) -> Long,
    private val fileExists: (String) -> Boolean,
) : AudioPlayerController {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null
    private val playbackMetrics = PlaybackStartMetrics(analytics::logEvent) { playbackNetworkType(context) }
    private var sources = mutableListOf<AudioSource>()
    private val _playbackEvents = MutableSharedFlow<PlaybackObservation>(extraBufferCapacity = 64)
    override val playbackEvents = _playbackEvents.asSharedFlow()
    private var occurrence = 0L
    private var lastObservation: PlaybackObservation? = null

    private fun observePlayback(discontinuity: Boolean = false) {
        val track = _currentTrack.value ?: return
        val sample =
            PlaybackObservation(
                occurrence,
                track,
                exoPlayer.currentPosition.coerceAtLeast(0),
                exoPlayer.duration.coerceAtLeast(0),
                exoPlayer.isPlaying,
                exoPlayer.playbackParameters.speed,
                discontinuity = discontinuity,
                completed = exoPlayer.playbackState == Player.STATE_ENDED,
            )
        lastObservation = sample
        _playbackEvents.tryEmit(sample)
    }

    private val _currentTrack = MutableStateFlow<PlayerTrack?>(null)
    override val currentTrack: StateFlow<PlayerTrack?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _progressMs = MutableStateFlow(0L)
    override val progressMs: StateFlow<Long> = _progressMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    override val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _bufferedPositionMs = MutableStateFlow(0L)
    override val bufferedPositionMs: StateFlow<Long> = _bufferedPositionMs.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.ALL)
    override val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _queue = MutableStateFlow<List<PlayerTrack>>(emptyList())
    override val queue: StateFlow<List<PlayerTrack>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    override val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _playerState = MutableStateFlow(PlayerState.IDLE)
    override val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _error = MutableStateFlow<PlayerError?>(null)
    override val error: StateFlow<PlayerError?> = _error.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    override val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    val exoPlayer: ExoPlayer =
        ExoPlayer
            .Builder(context)
            .setMediaSourceFactory(ResumeMediaSourceFactory(DefaultMediaSourceFactory(context), findResumePosition))
            .setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true, // handleAudioFocus
            ).setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(SEEK_INCREMENT_MS)
            .setSeekForwardIncrementMs(SEEK_INCREMENT_MS)
            .build()
            .also { player ->
                player.playbackParameters =
                    PlaybackParameters(speedFromStored(preferences.getInt(PrefsKeys.PLAYBACK_SPEED, 100)))
                _playbackSpeed.value = player.playbackParameters.speed
                player.repeatMode = Player.REPEAT_MODE_ALL
                player.addListener(createPlayerListener())
            }

    init {
        scope.launch {
            qualitySettings.quality.collect { quality ->
                updateQueuedSources(quality)
            }
        }
    }

    private fun createPlayerListener() =
        object : Player.Listener {
            override fun onEvents(
                player: Player,
                events: Player.Events,
            ) {
                val transitioned = events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)
                if (transitioned) {
                    playbackMetrics.selectSource(sources.getOrNull(player.currentMediaItemIndex))
                }
                if (transitioned || events.contains(Player.EVENT_IS_PLAYING_CHANGED)) {
                    playbackMetrics.onIsPlaying(player.isPlaying)
                }
                observePlayback()
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                // Media3 reports a cross-item seek before updating the current track/occurrence.
                if (!shouldEmitPositionDiscontinuity(oldPosition.mediaItemIndex, newPosition.mediaItemIndex)) return
                if (reason == Player.DISCONTINUITY_REASON_SEEK || reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT) {
                    observePlayback(discontinuity = true)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    // A failed player reports its error before it goes idle; keep the error visible.
                    Player.STATE_IDLE ->
                        _playerState.value = if (exoPlayer.playerError != null) PlayerState.ERROR else PlayerState.IDLE
                    Player.STATE_BUFFERING -> _playerState.value = PlayerState.LOADING
                    Player.STATE_READY -> {
                        _playerState.value = PlayerState.READY
                        _durationMs.value = exoPlayer.duration.coerceAtLeast(0)
                    }
                    Player.STATE_ENDED -> _playerState.value = PlayerState.ENDED
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
                if (playing) startProgressPolling() else stopProgressPolling()
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                _playbackSpeed.value = playbackParameters.speed
            }

            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int,
            ) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                    lastObservation?.let { last ->
                        _playbackEvents.tryEmit(last.copy(positionMs = last.durationMs, completed = true))
                    }
                }
                occurrence++
                _progressMs.value = exoPlayer.currentPosition.coerceAtLeast(0)
                _bufferedPositionMs.value = exoPlayer.bufferedPosition.coerceAtLeast(0)
                _durationMs.value = exoPlayer.duration.coerceAtLeast(0)
                _currentIndex.value = exoPlayer.currentMediaItemIndex
                updateCurrentTrack()
                updateQueuedSources(qualitySettings.quality.value)
                observePlayback(discontinuity = true)
            }

            override fun onPlayerErrorChanged(error: PlaybackException?) {
                _error.value =
                    error?.let {
                        PlayerError(
                            message = it.message ?: "Playback error",
                            code = it.errorCodeName.hashCode(),
                        )
                    }
                if (error != null) _playerState.value = PlayerState.ERROR
            }
        }

    private fun updateCurrentTrack() {
        val index = exoPlayer.currentMediaItemIndex
        val queueList = _queue.value
        if (index in queueList.indices) {
            _currentTrack.value = queueList[index]
        }
    }

    private fun updateQueuedSources(quality: AudioQuality) {
        queuedSourceUpdates(_queue.value, exoPlayer.currentMediaItemIndex, quality, findDownload, fileExists).forEach { (index, source) ->
            if (sources[index] != source) {
                sources[index] = source
                exoPlayer.replaceMediaItem(index, mediaItem(_queue.value[index], source))
            }
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob =
            scope.launch {
                while (isActive) {
                    _progressMs.value = exoPlayer.currentPosition.coerceAtLeast(0)
                    _bufferedPositionMs.value = exoPlayer.bufferedPosition.coerceAtLeast(0)
                    _durationMs.value = exoPlayer.duration.coerceAtLeast(0)
                    observePlayback()
                    delay(250)
                }
            }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    override fun loadTrack(
        track: PlayerTrack,
        playWhenReady: Boolean,
    ) {
        loadQueue(listOf(track), startIndex = 0, playWhenReady = playWhenReady)
    }

    private fun startPlaybackService() {
        try {
            // A plain start: Media3 moves the service to the foreground with its media notification while playing.
            context.startService(Intent(context, Class.forName("com.islamsenegal.player.PlaybackService")))
        } catch (_: Exception) {
            // Service not available
        }
    }

    override fun loadQueue(
        tracks: List<PlayerTrack>,
        startIndex: Int,
        playWhenReady: Boolean,
    ) {
        _queue.value = tracks
        sources = tracks.map { it.audioSource(qualitySettings.quality.value, findDownload, fileExists) }.toMutableList()
        playbackMetrics.selectSource(null)
        _error.value = null
        startPlaybackService()

        val mediaItems =
            tracks.mapIndexed { index, track -> mediaItem(track, sources[index]) }

        exoPlayer.setMediaItems(mediaItems, startIndex, C.TIME_UNSET)
        _progressMs.value = 0L
        _bufferedPositionMs.value = 0L
        _durationMs.value = 0L
        exoPlayer.playWhenReady = playWhenReady
        exoPlayer.prepare()

        _currentIndex.value = startIndex
        if (startIndex in tracks.indices) {
            _currentTrack.value = tracks[startIndex]
        }
    }

    override fun addToQueue(track: PlayerTrack) {
        val updatedQueue = _queue.value + track
        _queue.value = updatedQueue

        val source = track.audioSource(qualitySettings.quality.value, findDownload, fileExists)
        sources.add(source)
        exoPlayer.addMediaItem(mediaItem(track, source))
    }

    private fun mediaItem(
        track: PlayerTrack,
        source: AudioSource,
    ): MediaItem =
        MediaItem
            .Builder()
            .setMediaId(track.id.toString())
            .setUri(source.url)
            .setMediaMetadata(
                MediaMetadata
                    .Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setArtworkUri(webAddress(track.artworkUrl)?.let(Uri::parse))
                    .build(),
            ).build()

    override fun play() {
        if (exoPlayer.mediaItemCount == 0) return
        // Android stops the idle service while playback is paused, taking the media notification with it.
        startPlaybackService()
        // After an error the player is idle: preparing it again retries the current track from its position.
        if (exoPlayer.playbackState == Player.STATE_IDLE) exoPlayer.prepare()
        exoPlayer.play()
    }

    override fun pause() {
        exoPlayer.pause()
    }

    override fun togglePlayPause() {
        if (exoPlayer.isPlaying) pause() else play()
    }

    override fun skipToNext() {
        if (exoPlayer.hasNextMediaItem()) {
            exoPlayer.seekToNextMediaItem()
        }
    }

    override fun skipToPrevious() {
        if (exoPlayer.currentPosition > 3000) {
            exoPlayer.seekTo(0)
        } else if (exoPlayer.hasPreviousMediaItem()) {
            exoPlayer.seekToPreviousMediaItem()
        }
    }

    override fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs)
        // Progress polling stops while paused, so publish the new position now.
        _progressMs.value = positionMs
    }

    override fun seekBack() {
        exoPlayer.seekBack()
        _progressMs.value = exoPlayer.currentPosition.coerceAtLeast(0)
    }

    override fun seekForward() {
        exoPlayer.seekForward()
        _progressMs.value = exoPlayer.currentPosition.coerceAtLeast(0)
    }

    override fun setPlaybackSpeed(speed: Float) {
        if (speed !in PLAYBACK_SPEEDS) return
        exoPlayer.playbackParameters = PlaybackParameters(speed)
        preferences.putInt(PrefsKeys.PLAYBACK_SPEED, speedToStored(speed))
    }

    override fun seekToQueueItem(index: Int) {
        if (index in _queue.value.indices) {
            exoPlayer.seekToDefaultPosition(index)
        }
    }

    override fun playQueueItem(index: Int) {
        if (index in _queue.value.indices) {
            seekToQueueItem(index)
            play()
        }
    }

    override fun setRepeatMode(mode: RepeatMode) {
        _repeatMode.value = mode
        exoPlayer.repeatMode =
            when (mode) {
                RepeatMode.OFF -> Player.REPEAT_MODE_OFF
                RepeatMode.ONE -> Player.REPEAT_MODE_ONE
                RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            }
    }

    override fun release() {
        stopProgressPolling()
        scope.cancel()
        exoPlayer.release()
    }
}

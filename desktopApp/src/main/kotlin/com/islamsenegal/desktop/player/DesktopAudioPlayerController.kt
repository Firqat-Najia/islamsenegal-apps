package com.islamsenegal.desktop.player

import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.AudioQuality
import com.islamsenegal.player.PLAYBACK_SPEEDS
import com.islamsenegal.player.PlaybackObservation
import com.islamsenegal.player.PlayerError
import com.islamsenegal.player.PlayerState
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.RepeatMode
import com.islamsenegal.player.SEEK_INCREMENT_MS
import com.islamsenegal.player.audioSource
import com.islamsenegal.player.seekTarget
import javafx.application.Platform
import javafx.embed.swing.JFXPanel
import javafx.scene.media.Media
import javafx.scene.media.MediaException
import javafx.scene.media.MediaPlayer
import javafx.util.Duration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities

class DesktopAudioPlayerController : AudioPlayerController {
    private val _playbackEvents = MutableSharedFlow<PlaybackObservation>(extraBufferCapacity = 64)
    override val playbackEvents = _playbackEvents.asSharedFlow()

    private val _currentTrack = MutableStateFlow<PlayerTrack?>(null)
    override val currentTrack = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying = _isPlaying.asStateFlow()

    private val _progressMs = MutableStateFlow(0L)
    override val progressMs = _progressMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    override val durationMs = _durationMs.asStateFlow()

    private val _bufferedPositionMs = MutableStateFlow(0L)
    override val bufferedPositionMs = _bufferedPositionMs.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    override val repeatMode = _repeatMode.asStateFlow()

    private val _queue = MutableStateFlow<List<PlayerTrack>>(emptyList())
    override val queue = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    override val currentIndex = _currentIndex.asStateFlow()

    private val _playerState = MutableStateFlow(PlayerState.IDLE)
    override val playerState = _playerState.asStateFlow()

    private val _error = MutableStateFlow<PlayerError?>(null)
    override val error = _error.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    override val playbackSpeed = _playbackSpeed.asStateFlow()

    // The launcher owns one controller for the lifetime of the app. Media state and callbacks are confined to JavaFX.
    private var player: MediaPlayer? = null
    private var occurrence = 0L
    private var wantsPlayback = false
    private var requestedStartMs = 0L
    private var seekPending = false
    private var released = false
    private val releaseFinished = CountDownLatch(1)

    init {
        val startJavaFx =
            Runnable {
                JFXPanel()
                Platform.setImplicitExit(false)
            }
        if (SwingUtilities.isEventDispatchThread()) {
            startJavaFx.run()
        } else {
            SwingUtilities.invokeAndWait(startJavaFx)
        }
    }

    override fun loadTrack(
        track: PlayerTrack,
        playWhenReady: Boolean,
    ) = loadQueue(listOf(track), startIndex = 0, playWhenReady = playWhenReady)

    fun loadTrack(
        track: PlayerTrack,
        positionMs: Long,
    ) = onJavaFx {
        _queue.value = listOf(track)
        loadItem(0, resumeAtMs = positionMs)
    }

    override fun loadQueue(
        tracks: List<PlayerTrack>,
        startIndex: Int,
        playWhenReady: Boolean,
    ) = loadQueueFromPosition(tracks, startIndex, 0L, playWhenReady)

    internal fun loadQueueFromPosition(
        tracks: List<PlayerTrack>,
        startIndex: Int,
        positionMs: Long,
        playWhenReady: Boolean = true,
    ) {
        val snapshot = tracks.toList()
        onJavaFx {
            _queue.value = snapshot
            if (snapshot.isEmpty()) {
                disposePlayer()
                resetTrack(null, 0)
            } else {
                loadItem(startIndex.coerceIn(snapshot.indices), playWhenReady, resumeAtMs = positionMs)
            }
        }
    }

    override fun addToQueue(track: PlayerTrack) =
        onJavaFx {
            _queue.value = _queue.value + track
            if (_currentTrack.value == null) loadItem(0, playWhenReady = false)
        }

    override fun play() = onJavaFx { playCurrent() }

    override fun pause() = onJavaFx { pauseCurrent() }

    override fun togglePlayPause() =
        onJavaFx {
            if (wantsPlayback) pauseCurrent() else playCurrent()
        }

    override fun skipToNext() = onJavaFx { nextIndex()?.let { loadItem(it) } }

    override fun skipToPrevious() =
        onJavaFx {
            val index = _currentIndex.value
            when {
                _progressMs.value > 3_000 -> seekCurrent(0L)
                index > 0 -> loadItem(index - 1)
                _repeatMode.value == RepeatMode.ALL -> loadItem(_queue.value.lastIndex)
            }
        }

    override fun seekTo(positionMs: Long) = onJavaFx { seekCurrent(positionMs) }

    override fun seekBack() = onJavaFx { seekCurrent(seekTarget(_progressMs.value, -SEEK_INCREMENT_MS, _durationMs.value)) }

    override fun seekForward() = onJavaFx { seekCurrent(seekTarget(_progressMs.value, SEEK_INCREMENT_MS, _durationMs.value)) }

    override fun seekToQueueItem(index: Int) = onJavaFx { loadItem(index) }

    override fun setPlaybackSpeed(speed: Float) =
        onJavaFx {
            if (speed in PLAYBACK_SPEEDS) {
                _playbackSpeed.value = speed
                player?.rate = speed.toDouble()
                observePlayback()
            }
        }

    override fun setRepeatMode(mode: RepeatMode) = onJavaFx { _repeatMode.value = mode }

    override fun release() =
        onJavaFx {
            released = true
            try {
                disposePlayer()
                _queue.value = emptyList()
                resetTrack(null, 0)
                Platform.exit()
            } finally {
                releaseFinished.countDown()
            }
        }

    internal fun awaitRelease() {
        // A native media backend can stall during disposal. The launcher can exit once local state is saved.
        releaseFinished.await(2, TimeUnit.SECONDS)
    }

    private fun onJavaFx(action: () -> Unit) {
        if (Platform.isFxApplicationThread()) {
            if (!released) action()
        } else {
            Platform.runLater {
                if (!released) action()
            }
        }
    }

    private fun loadItem(
        index: Int,
        playWhenReady: Boolean = true,
        resumeAtMs: Long = 0L,
    ) {
        val track = _queue.value.getOrNull(index) ?: return
        disposePlayer()
        resetTrack(track, index)
        occurrence++
        wantsPlayback = playWhenReady
        requestedStartMs = resumeAtMs
        _playerState.value = PlayerState.LOADING

        val source = track.audioSource(AudioQuality.STANDARD).url
        val active =
            try {
                val uri = if (source.startsWith('/')) Path.of(source).toUri().toString() else source
                MediaPlayer(Media(uri))
            } catch (failure: MediaException) {
                fail(failure)
                return
            } catch (failure: IllegalArgumentException) {
                fail(failure)
                return
            } catch (failure: UnsupportedOperationException) {
                fail(failure)
                return
            }
        player = active
        configurePlayer(active, resumeAtMs)
    }

    private fun configurePlayer(
        active: MediaPlayer,
        resumeAtMs: Long,
    ) {
        active.rate = _playbackSpeed.value.toDouble()
        active.setOnError { if (player === active) fail(active.error) }
        active.media.setOnError { if (player === active) fail(active.media.error) }
        active.setOnEndOfMedia { if (player === active) onTrackEnd() }
        active.currentTimeProperty().addListener { _, _, time ->
            if (player === active && _playerState.value != PlayerState.ENDED) {
                time.toKnownMillis()?.let {
                    if (it != _progressMs.value) {
                        _progressMs.value = it
                        observePlayback(discontinuity = seekPending)
                        seekPending = false
                    }
                }
            }
        }
        active.totalDurationProperty().addListener { _, _, duration ->
            if (player === active) duration.toKnownMillis()?.let { _durationMs.value = it }
        }
        active.bufferProgressTimeProperty().addListener { _, _, position ->
            if (player === active) position.toKnownMillis()?.let { _bufferedPositionMs.value = it }
        }
        active.statusProperty().addListener { _, _, status ->
            if (player === active) onStatusChanged(active, status, resumeAtMs)
        }
        onStatusChanged(active, active.status, resumeAtMs)
    }

    private fun onStatusChanged(
        active: MediaPlayer,
        status: MediaPlayer.Status?,
        resumeAtMs: Long,
    ) {
        if (_playerState.value == PlayerState.ENDED) return
        _isPlaying.value = status == MediaPlayer.Status.PLAYING
        _playerState.value =
            when (status) {
                null, MediaPlayer.Status.UNKNOWN, MediaPlayer.Status.STALLED -> PlayerState.LOADING
                MediaPlayer.Status.HALTED -> {
                    fail(active.error)
                    return
                }
                MediaPlayer.Status.DISPOSED -> return
                else -> PlayerState.READY
            }
        if (status == MediaPlayer.Status.READY) {
            active.totalDuration.toKnownMillis()?.let { _durationMs.value = it }
            if (resumeAtMs > 0L) seekCurrent(resumeAtMs)
            if (wantsPlayback) active.play()
        }
        observePlayback()
    }

    private fun playCurrent() {
        when (_playerState.value) {
            PlayerState.ERROR -> loadItem(_currentIndex.value, resumeAtMs = _progressMs.value.takeIf { it > 0 } ?: requestedStartMs)
            PlayerState.ENDED -> loadItem(_currentIndex.value)
            else -> {
                wantsPlayback = true
                player?.takeIf { it.status != null && it.status != MediaPlayer.Status.UNKNOWN }?.play()
            }
        }
    }

    private fun pauseCurrent() {
        wantsPlayback = false
        player?.pause()
    }

    private fun seekCurrent(positionMs: Long) {
        val active = player ?: return
        val target = seekTarget(positionMs, 0, _durationMs.value)
        if (_playerState.value == PlayerState.ENDED) {
            loadItem(_currentIndex.value, playWhenReady = false, resumeAtMs = target)
        } else {
            seekPending = target != _progressMs.value
            active.seek(Duration.millis(target.toDouble()))
        }
    }

    private fun onTrackEnd() {
        wantsPlayback = false
        _isPlaying.value = false
        _playerState.value = PlayerState.ENDED
        if (_durationMs.value > 0L) _progressMs.value = _durationMs.value
        observePlayback(completed = true)

        val next = if (_repeatMode.value == RepeatMode.ONE) _currentIndex.value else nextIndex()
        next?.let { loadItem(it) }
    }

    private fun nextIndex(): Int? {
        val next = _currentIndex.value + 1
        return when {
            next < _queue.value.size -> next
            _repeatMode.value == RepeatMode.ALL && _queue.value.isNotEmpty() -> 0
            else -> null
        }
    }

    private fun fail(failure: Throwable?) {
        wantsPlayback = false
        _isPlaying.value = false
        _playerState.value = PlayerState.ERROR
        val mediaType = (failure as? MediaException)?.type
        val code =
            when {
                mediaType == MediaException.Type.MEDIA_UNAVAILABLE -> ERROR_UNAVAILABLE
                mediaType == MediaException.Type.MEDIA_INACCESSIBLE ||
                    failure is IOException ||
                    failure?.cause is IOException -> ERROR_NETWORK
                else -> ERROR_MEDIA
            }
        _error.value = PlayerError(failure?.message ?: "Audio playback failed", code)
        observePlayback()
        disposePlayer()
    }

    private fun disposePlayer() {
        val previous = player
        player = null
        previous?.dispose()
    }

    private fun resetTrack(
        track: PlayerTrack?,
        index: Int,
    ) {
        wantsPlayback = false
        seekPending = false
        _currentIndex.value = index
        _currentTrack.value = track
        _isPlaying.value = false
        _progressMs.value = 0L
        _durationMs.value = track?.durationMs ?: 0L
        _bufferedPositionMs.value = 0L
        _playerState.value = PlayerState.IDLE
        _error.value = null
    }

    private fun observePlayback(
        discontinuity: Boolean = false,
        completed: Boolean = false,
    ) {
        val track = _currentTrack.value ?: return
        _playbackEvents.tryEmit(
            PlaybackObservation(
                occurrence = occurrence,
                track = track,
                positionMs = _progressMs.value,
                durationMs = _durationMs.value,
                playing = _isPlaying.value,
                speed = _playbackSpeed.value,
                discontinuity = discontinuity,
                completed = completed,
            ),
        )
    }

    private fun Duration?.toKnownMillis(): Long? = this?.toMillis()?.takeIf { it.isFinite() && it >= 0.0 }?.toLong()

    companion object {
        const val ERROR_MEDIA = 0
        const val ERROR_NETWORK = 1
        const val ERROR_UNAVAILABLE = 2
    }
}

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.islamsenegal.player

import com.islamsenegal.data.models.webAddress
import com.islamsenegal.data.remote.getAtMost
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.PrefsKeys
import io.ktor.client.HttpClient
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.setActive
import platform.AVFoundation.AVAudioTimePitchAlgorithmTimeDomain
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVPlayerItemStatusReadyToPlay
import platform.AVFoundation.AVPlayerItemStatusUnknown
import platform.AVFoundation.AVPlayerTimeControlStatusPlaying
import platform.AVFoundation.addPeriodicTimeObserverForInterval
import platform.AVFoundation.audioTimePitchAlgorithm
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.defaultRate
import platform.AVFoundation.duration
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.rate
import platform.AVFoundation.removeTimeObserver
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.AVFoundation.seekToTime
import platform.AVFoundation.timeControlStatus
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMake
import platform.Foundation.NSData
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSURL
import platform.Foundation.dataWithBytes
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemArtwork
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyDefaultPlaybackRate
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.UIKit.UIImage

class IosAudioPlayerController(
    private val preferences: AppPreferences,
    private val qualitySettings: AudioQualitySettings,
    private val findDownload: (Int) -> String?,
    private val httpClient: HttpClient,
    private val fileExists: (String) -> Boolean,
) : AudioPlayerController {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null
    private val avPlayer = AVPlayer()
    private val _playbackEvents = MutableSharedFlow<PlaybackObservation>(extraBufferCapacity = 64)
    override val playbackEvents = _playbackEvents.asSharedFlow()
    private var occurrence = 0L
    private var seeking = false

    private fun observePlayback(
        completed: Boolean = false,
        discontinuity: Boolean = false,
    ) {
        val track = _currentTrack.value ?: return
        val position = CMTimeGetSeconds(avPlayer.currentTime())
        if (!position.isFinite()) return
        _playbackEvents.tryEmit(
            PlaybackObservation(
                occurrence,
                track,
                (position * 1000).toLong(),
                _durationMs.value,
                !seeking && avPlayer.timeControlStatus == AVPlayerTimeControlStatusPlaying,
                _playbackSpeed.value,
                discontinuity = seeking || discontinuity,
                completed = completed,
            ),
        )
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

    private var timeObserver: Any? = null
    private var cachedArtworkUrl: String? = null
    private var cachedArtwork: MPMediaItemArtwork? = null
    private var artworkJob: Job? = null

    // Where a reloaded item resumes once it is ready; an item can't seek before then.
    private var pendingSeekMs: Long? = null

    init {
        val storedSpeed = speedFromStored(preferences.getInt(PrefsKeys.PLAYBACK_SPEED, 100))
        avPlayer.defaultRate = storedSpeed
        _playbackSpeed.value = storedSpeed
        setupAudioSession()
        setupRemoteCommandCenter()
        setupTimeObserver()
        observeTrackEnd()
    }

    private fun setupAudioSession() {
        val session = AVAudioSession.sharedInstance()
        try {
            session.setCategory(AVAudioSessionCategoryPlayback, null)
            session.setActive(true, null)
        } catch (_: Exception) {
            // Audio session setup failed
        }

        // Handle audio interruptions (phone calls, etc.)
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVAudioSessionInterruptionNotification,
            `object` = session,
            queue = null,
        ) { notification ->
            val userInfo = notification?.userInfo ?: return@addObserverForName
            val typeValue = userInfo[AVAudioSessionInterruptionTypeKey] as? Long ?: return@addObserverForName
            if (typeValue == 1L) { // Began
                pause()
            } else { // Ended
                play()
            }
        }
    }

    private fun setupRemoteCommandCenter() {
        val commandCenter = MPRemoteCommandCenter.sharedCommandCenter()

        commandCenter.playCommand.addTargetWithHandler { _ ->
            play()
            0 // MPRemoteCommandHandlerStatusSuccess
        }
        commandCenter.pauseCommand.addTargetWithHandler { _ ->
            pause()
            0
        }
        commandCenter.nextTrackCommand.addTargetWithHandler { _ ->
            skipToNext()
            0
        }
        commandCenter.previousTrackCommand.addTargetWithHandler { _ ->
            skipToPrevious()
            0
        }
        commandCenter.skipBackwardCommand.preferredIntervals = listOf(SEEK_INCREMENT_MS / 1000.0)
        commandCenter.skipBackwardCommand.setEnabled(true)
        commandCenter.skipBackwardCommand.addTargetWithHandler { _ ->
            seekBack()
            0
        }
        commandCenter.skipForwardCommand.preferredIntervals = listOf(SEEK_INCREMENT_MS / 1000.0)
        commandCenter.skipForwardCommand.setEnabled(true)
        commandCenter.skipForwardCommand.addTargetWithHandler { _ ->
            seekForward()
            0
        }
        commandCenter.changePlaybackPositionCommand.setEnabled(true)
        commandCenter.changePlaybackPositionCommand.addTargetWithHandler { event ->
            val positionEvent = event as? MPChangePlaybackPositionCommandEvent
            positionEvent?.let {
                val positionMs = (it.positionTime * 1000).toLong()
                seekTo(positionMs)
            }
            0
        }
    }

    private fun setupTimeObserver() {
        val interval = CMTimeMake(value = 250, timescale = 1000) // 250ms
        timeObserver =
            avPlayer.addPeriodicTimeObserverForInterval(interval, null) { time ->
                val currentSeconds = CMTimeGetSeconds(time)
                if (pendingSeekMs == null && !currentSeconds.isNaN() && !currentSeconds.isInfinite()) {
                    _progressMs.value = (currentSeconds * 1000).toLong()
                }

                avPlayer.currentItem?.let { item ->
                    val durationSeconds = CMTimeGetSeconds(item.duration)
                    if (!durationSeconds.isNaN() && !durationSeconds.isInfinite()) {
                        _durationMs.value = (durationSeconds * 1000).toLong()
                    }
                }

                _isPlaying.value = avPlayer.timeControlStatus == AVPlayerTimeControlStatusPlaying
                observePlayback()
                updateNowPlayingInfo()
            }
    }

    private fun observeTrackEnd() {
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = null,
            queue = null,
        ) { notification ->
            if (notification?.`object` == avPlayer.currentItem) handleTrackEnd()
        }
    }

    private fun handleTrackEnd() {
        observePlayback(completed = true)
        val queueList = _queue.value
        val index = _currentIndex.value

        when (_repeatMode.value) {
            RepeatMode.ONE -> {
                occurrence++
                restartCurrentItem()
                avPlayer.play()
            }
            RepeatMode.ALL -> {
                val nextIndex = if (index + 1 >= queueList.size) 0 else index + 1
                loadItemAtIndex(nextIndex)
            }
            RepeatMode.OFF -> {
                if (index + 1 < queueList.size) {
                    loadItemAtIndex(index + 1)
                } else {
                    _playerState.value = PlayerState.ENDED
                    _isPlaying.value = false
                }
            }
        }
    }

    private fun restartCurrentItem() {
        avPlayer.seekToTime(CMTimeMake(value = 0, timescale = 1000), completionHandler = { finished ->
            if (finished) {
                scope.launch { observePlayback() }
            }
        })
        _progressMs.value = 0L
        updateNowPlayingInfo()
    }

    private fun loadItemAtIndex(
        index: Int,
        playWhenReady: Boolean = true,
        startPositionMs: Long = 0L,
        newOccurrence: Boolean = true,
    ) {
        val queueList = _queue.value
        if (index !in queueList.indices) return
        pendingSeekMs = startPositionMs.takeIf { it > 0 }

        val track = queueList[index]
        if (newOccurrence) occurrence++
        seeking = false
        if (!playWhenReady) {
            avPlayer.pause()
            _isPlaying.value = false
        }
        _currentIndex.value = index
        _currentTrack.value = track
        _progressMs.value = 0L
        _bufferedPositionMs.value = 0L
        _durationMs.value = 0L
        _error.value = null
        _playerState.value = PlayerState.LOADING

        val source = track.audioSource(qualitySettings.quality.value, findDownload, fileExists)
        // A download is the only source read as a file; a stream is always an http(s) address.
        val url =
            if (source.url.isEmpty()) {
                null
            } else if (source.isLocal) {
                NSURL.fileURLWithPath(source.url)
            } else {
                NSURL.URLWithString(source.url)
            }
        if (url == null) {
            avPlayer.pause()
            avPlayer.replaceCurrentItemWithPlayerItem(null)
            _isPlaying.value = false
            _playerState.value = PlayerState.ERROR
            _error.value = PlayerError(message = "Playback failed")
            loadArtwork(track.artworkUrl)
            updateNowPlayingInfo()
            return
        }
        val playerItem = AVPlayerItem(uRL = url)
        playerItem.audioTimePitchAlgorithm = AVAudioTimePitchAlgorithmTimeDomain
        avPlayer.replaceCurrentItemWithPlayerItem(playerItem)
        observePlayback(discontinuity = true)

        if (playWhenReady) {
            avPlayer.play()
        }

        loadArtwork(track.artworkUrl)
        updateNowPlayingInfo()
        observeItemStatus(playerItem)
    }

    private fun observeItemStatus(item: AVPlayerItem) {
        scope.launch {
            // Poll for item status
            while (isActive) {
                if (item != avPlayer.currentItem) break
                when (item.status) {
                    AVPlayerItemStatusReadyToPlay -> {
                        _playerState.value = PlayerState.READY
                        pendingSeekMs?.let(::seekTo)
                        pendingSeekMs = null
                        val durationSeconds = CMTimeGetSeconds(item.duration)
                        if (!durationSeconds.isNaN() && !durationSeconds.isInfinite()) {
                            _durationMs.value = (durationSeconds * 1000).toLong()
                        }
                        break
                    }
                    AVPlayerItemStatusFailed -> {
                        _playerState.value = PlayerState.ERROR
                        _isPlaying.value = false
                        _error.value =
                            PlayerError(
                                message = item.error?.localizedDescription ?: "Playback failed",
                            )
                        break
                    }
                    AVPlayerItemStatusUnknown -> {
                        delay(100)
                    }
                }
            }
        }
    }

    private fun updateNowPlayingInfo() {
        val track = _currentTrack.value ?: return
        val info = mutableMapOf<Any?, Any?>()
        info[MPMediaItemPropertyTitle] = track.title
        info[MPMediaItemPropertyArtist] = track.artist
        info[MPMediaItemPropertyPlaybackDuration] = _durationMs.value / 1000.0
        info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = _progressMs.value / 1000.0
        info[MPNowPlayingInfoPropertyPlaybackRate] = if (_isPlaying.value) _playbackSpeed.value.toDouble() else 0.0
        info[MPNowPlayingInfoPropertyDefaultPlaybackRate] = _playbackSpeed.value.toDouble()

        // Add cached artwork if available
        cachedArtwork?.let { artwork ->
            info[MPMediaItemPropertyArtwork] = artwork
        }

        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = info
    }

    private fun loadArtwork(urlString: String?) {
        val address = webAddress(urlString)
        if (address != null && address == cachedArtworkUrl) return
        // A late failure of an earlier download must not clear the address when the same cover is loaded again.
        artworkJob?.cancel()
        if (address == null) {
            cachedArtworkUrl = null
            cachedArtwork = null
            updateNowPlayingInfo()
            return
        }
        cachedArtworkUrl = address
        cachedArtwork = null

        artworkJob =
            scope.launch(Dispatchers.Default) {
                try {
                    val bytes = httpClient.getAtMost(address, ARTWORK_MAX_BYTES, ARTWORK_TIMEOUT_MS)
                    if (bytes == null || bytes.isEmpty()) return@launch
                    val data = bytes.usePinned { NSData.dataWithBytes(it.addressOf(0), bytes.size.toULong()) }
                    val image = UIImage.imageWithData(data) ?: return@launch
                    // The size comes from the image header, so an oversized picture is dropped before it is decoded.
                    if (image.size.useContents { width > ARTWORK_MAX_SIDE || height > ARTWORK_MAX_SIDE }) return@launch
                    val artwork = MPMediaItemArtwork(boundsSize = image.size) { _ -> image }
                    // Update now playing info only if the track has not changed while the image was downloading.
                    launch(Dispatchers.Main) {
                        if (cachedArtworkUrl == address) {
                            cachedArtwork = artwork
                            updateNowPlayingInfo()
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Allow a later call for this track to try fetching the cover again.
                    launch(Dispatchers.Main) {
                        if (cachedArtworkUrl == address) cachedArtworkUrl = null
                    }
                }
            }
    }

    override fun loadTrack(
        track: PlayerTrack,
        playWhenReady: Boolean,
    ) {
        loadQueue(listOf(track), startIndex = 0, playWhenReady = playWhenReady)
    }

    override fun loadQueue(
        tracks: List<PlayerTrack>,
        startIndex: Int,
        playWhenReady: Boolean,
    ) {
        _queue.value = tracks
        loadItemAtIndex(startIndex, playWhenReady)
    }

    override fun addToQueue(track: PlayerTrack) {
        _queue.value = _queue.value + track
    }

    override fun play() {
        if (_playerState.value == PlayerState.ERROR) {
            // A failed item can't play again: load it anew and return to where it stopped.
            loadItemAtIndex(_currentIndex.value, startPositionMs = _progressMs.value, newOccurrence = false)
            if (_playerState.value != PlayerState.ERROR) {
                _isPlaying.value = true
            }
            return
        }
        avPlayer.play()
        _isPlaying.value = true
        updateNowPlayingInfo()
    }

    override fun pause() {
        avPlayer.pause()
        observePlayback()
        _isPlaying.value = false
        updateNowPlayingInfo()
    }

    override fun togglePlayPause() {
        if (_isPlaying.value) pause() else play()
    }

    override fun skipToNext() {
        val queueList = _queue.value
        val index = _currentIndex.value
        if (queueList.isEmpty()) return

        val nextIndex =
            if (index + 1 >= queueList.size) {
                if (_repeatMode.value == RepeatMode.ALL) 0 else return
            } else {
                index + 1
            }
        loadItemAtIndex(nextIndex)
    }

    override fun skipToPrevious() {
        if (_progressMs.value > 3000) {
            seekTo(0)
        } else {
            val index = _currentIndex.value
            if (index > 0) {
                loadItemAtIndex(index - 1)
            } else if (_repeatMode.value == RepeatMode.ALL && _queue.value.isNotEmpty()) {
                loadItemAtIndex(_queue.value.size - 1)
            }
        }
    }

    override fun seekTo(positionMs: Long) {
        if (avPlayer.currentItem?.status != AVPlayerItemStatusReadyToPlay) {
            pendingSeekMs = positionMs
            _progressMs.value = positionMs
            return
        }
        seeking = true
        observePlayback(discontinuity = true)
        val time = CMTimeMake(value = positionMs, timescale = 1000)
        avPlayer.seekToTime(time, completionHandler = { finished ->
            scope.launch {
                seeking = false
                if (finished) {
                    observePlayback(discontinuity = true)
                }
            }
        })
        _progressMs.value = positionMs
        updateNowPlayingInfo()
    }

    override fun seekBack() = seekTo(seekTarget(_progressMs.value, -SEEK_INCREMENT_MS, _durationMs.value))

    override fun seekForward() = seekTo(seekTarget(_progressMs.value, SEEK_INCREMENT_MS, _durationMs.value))

    override fun setPlaybackSpeed(speed: Float) {
        if (speed !in PLAYBACK_SPEEDS) return
        avPlayer.defaultRate = speed
        if (avPlayer.rate != 0f) avPlayer.rate = speed
        _playbackSpeed.value = speed
        preferences.putInt(PrefsKeys.PLAYBACK_SPEED, speedToStored(speed))
        updateNowPlayingInfo()
    }

    override fun seekToQueueItem(index: Int) {
        loadItemAtIndex(index)
    }

    override fun setRepeatMode(mode: RepeatMode) {
        _repeatMode.value = mode
    }

    override fun release() {
        progressJob?.cancel()
        avPlayer.pause()
        val observer = timeObserver
        if (observer != null) {
            avPlayer.removeTimeObserver(observer)
            timeObserver = null
        }
    }
}

// Covers are 500 px thumbnails of a few dozen kilobytes: the lock screen shows nothing far beyond that.
private const val ARTWORK_MAX_BYTES = 2 * 1024 * 1024
private const val ARTWORK_TIMEOUT_MS = 15_000L
private const val ARTWORK_MAX_SIDE = 2048.0

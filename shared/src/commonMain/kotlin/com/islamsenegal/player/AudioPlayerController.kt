package com.islamsenegal.player

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface AudioPlayerController {
    val playbackEvents: SharedFlow<PlaybackObservation>

    // State (observed by UI)
    val currentTrack: StateFlow<PlayerTrack?>
    val isPlaying: StateFlow<Boolean>
    val progressMs: StateFlow<Long>
    val durationMs: StateFlow<Long>
    val bufferedPositionMs: StateFlow<Long>
    val repeatMode: StateFlow<RepeatMode>
    val queue: StateFlow<List<PlayerTrack>>
    val currentIndex: StateFlow<Int>
    val playerState: StateFlow<PlayerState>
    val error: StateFlow<PlayerError?>
    val playbackSpeed: StateFlow<Float>

    // Commands
    fun loadTrack(
        track: PlayerTrack,
        playWhenReady: Boolean = true,
    )

    fun loadQueue(
        tracks: List<PlayerTrack>,
        startIndex: Int = 0,
        playWhenReady: Boolean = true,
    )

    fun addToQueue(track: PlayerTrack)

    fun play()

    fun pause()

    fun togglePlayPause()

    fun skipToNext()

    fun skipToPrevious()

    fun seekTo(positionMs: Long)

    fun seekBack()

    fun seekForward()

    fun seekToQueueItem(index: Int)

    fun playQueueItem(index: Int) = seekToQueueItem(index)

    fun setPlaybackSpeed(speed: Float)

    fun setRepeatMode(mode: RepeatMode)

    fun release()
}

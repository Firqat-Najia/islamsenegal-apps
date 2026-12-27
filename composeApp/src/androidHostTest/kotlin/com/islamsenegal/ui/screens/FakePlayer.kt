package com.islamsenegal.ui.screens

import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.PlaybackObservation
import com.islamsenegal.player.PlayerError
import com.islamsenegal.player.PlayerState
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.RepeatMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakePlayer : AudioPlayerController {
    override val playbackEvents = MutableSharedFlow<PlaybackObservation>()
    override val currentTrack = MutableStateFlow<PlayerTrack?>(null)
    override val isPlaying = MutableStateFlow(false)
    override val progressMs = MutableStateFlow(0L)
    override val durationMs = MutableStateFlow(0L)
    override val bufferedPositionMs = MutableStateFlow(0L)
    override val repeatMode = MutableStateFlow(RepeatMode.OFF)
    override val queue = MutableStateFlow(emptyList<PlayerTrack>())
    override val currentIndex = MutableStateFlow(-1)
    override val playerState = MutableStateFlow(PlayerState.IDLE)
    override val error = MutableStateFlow<PlayerError?>(null)
    override val playbackSpeed = MutableStateFlow(1f)

    override fun loadQueue(
        tracks: List<PlayerTrack>,
        startIndex: Int,
        playWhenReady: Boolean,
    ) {
        queue.value = tracks
        currentIndex.value = startIndex
    }

    override fun loadTrack(
        track: PlayerTrack,
        playWhenReady: Boolean,
    ) = Unit

    override fun addToQueue(track: PlayerTrack) = Unit

    override fun play() = Unit

    override fun pause() = Unit

    override fun togglePlayPause() = Unit

    override fun skipToNext() = Unit

    override fun skipToPrevious() = Unit

    override fun seekTo(positionMs: Long) = Unit

    override fun seekBack() = Unit

    override fun seekForward() = Unit

    override fun seekToQueueItem(index: Int) = Unit

    override fun setPlaybackSpeed(speed: Float) = Unit

    override fun setRepeatMode(mode: RepeatMode) = Unit

    override fun release() = Unit
}

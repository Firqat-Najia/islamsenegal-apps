package com.islamsenegal.player

/** A snapshot at a playback boundary or progress tick, including same-track restarts. */
data class PlaybackObservation(
    val occurrence: Long,
    val track: PlayerTrack,
    val positionMs: Long,
    val durationMs: Long,
    val playing: Boolean,
    val speed: Float = 1f,
    val discontinuity: Boolean = false,
    val completed: Boolean = false,
)

package com.islamsenegal.player

fun upcomingTrackIndices(
    queueSize: Int,
    currentIndex: Int,
    repeatMode: RepeatMode,
): List<Int> {
    if (currentIndex !in 0 until queueSize || repeatMode == RepeatMode.ONE) return emptyList()

    val remaining = currentIndex + 1 until queueSize
    return if (repeatMode == RepeatMode.ALL) remaining + (0 until currentIndex) else remaining.toList()
}

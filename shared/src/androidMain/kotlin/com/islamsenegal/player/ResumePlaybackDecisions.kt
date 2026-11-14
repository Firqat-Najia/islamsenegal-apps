package com.islamsenegal.player

internal fun resumeStartPositionMs(
    started: Boolean,
    mediaId: String,
    resumePosition: (Int) -> Long,
): Long = if (started) 0L else runCatching { mediaId.toIntOrNull()?.let(resumePosition) ?: 0L }.getOrDefault(0L)

internal fun shouldEmitPositionDiscontinuity(
    oldMediaItemIndex: Int,
    newMediaItemIndex: Int,
): Boolean = oldMediaItemIndex == newMediaItemIndex

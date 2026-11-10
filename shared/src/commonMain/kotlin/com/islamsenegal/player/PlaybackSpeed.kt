package com.islamsenegal.player

import kotlin.math.roundToInt

val PLAYBACK_SPEEDS: List<Float> = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

const val SEEK_INCREMENT_MS = 30_000L

/** Clamps to `[0, durationMs]`; an unknown duration (<= 0) only clamps at 0. */
fun seekTarget(
    positionMs: Long,
    deltaMs: Long,
    durationMs: Long,
): Long {
    val target = (positionMs + deltaMs).coerceAtLeast(0L)
    return if (durationMs > 0L) target.coerceAtMost(durationMs) else target
}

fun speedFromStored(stored: Int): Float = PLAYBACK_SPEEDS.firstOrNull { speedToStored(it) == stored } ?: 1.0f

fun nextPlaybackSpeed(current: Float): Float = PLAYBACK_SPEEDS.firstOrNull { it > current } ?: PLAYBACK_SPEEDS.first()

fun speedToStored(speed: Float): Int = (speed * 100).roundToInt()

/** `1f` -> "1×", `1.25f` -> "1.25×", `1.5f` -> "1.5×". */
fun formatPlaybackSpeed(speed: Float): String {
    val hundredths = speedToStored(speed)
    val fraction = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
    return if (fraction.isEmpty()) "${hundredths / 100}×" else "${hundredths / 100}.$fraction×"
}

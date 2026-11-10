package com.islamsenegal.player

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackSpeedTest {
    @Test
    fun stepsAreExact() {
        assertEquals(listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f), PLAYBACK_SPEEDS)
        assertEquals(30_000L, SEEK_INCREMENT_MS)
    }

    @Test
    fun speedCyclesThroughEveryStepAndWraps() {
        val cycle = generateSequence(1f, ::nextPlaybackSpeed).take(7).toList()
        assertEquals(listOf(1f, 1.25f, 1.5f, 1.75f, 2f, 0.75f, 1f), cycle)
    }

    @Test
    fun seekTargetMovesWithinBounds() {
        assertEquals(40_000L, seekTarget(10_000, SEEK_INCREMENT_MS, 100_000))
        assertEquals(70_000L, seekTarget(100_000, -SEEK_INCREMENT_MS, 200_000))
    }

    @Test
    fun seekTargetClampsAtZero() {
        assertEquals(0L, seekTarget(10_000, -SEEK_INCREMENT_MS, 100_000))
    }

    @Test
    fun seekTargetClampsAtDuration() {
        assertEquals(100_000L, seekTarget(90_000, SEEK_INCREMENT_MS, 100_000))
    }

    @Test
    fun seekTargetWithUnknownDurationOnlyClampsAtZero() {
        assertEquals(130_000L, seekTarget(100_000, SEEK_INCREMENT_MS, 0))
        assertEquals(0L, seekTarget(10_000, -SEEK_INCREMENT_MS, -1))
    }

    @Test
    fun storedSpeedRoundTripsForEveryStep() {
        PLAYBACK_SPEEDS.forEach { assertEquals(it, speedFromStored(speedToStored(it))) }
        assertEquals(125, speedToStored(1.25f))
    }

    @Test
    fun unknownStoredSpeedFallsBackToNormal() {
        listOf(0, 42, 300).forEach { assertEquals(1.0f, speedFromStored(it)) }
    }

    @Test
    fun speedLabelDropsTrailingZeros() {
        assertEquals("1×", formatPlaybackSpeed(1f))
        assertEquals("1.25×", formatPlaybackSpeed(1.25f))
        assertEquals("0.75×", formatPlaybackSpeed(0.75f))
        assertEquals("1.5×", formatPlaybackSpeed(1.5f))
        assertEquals("2×", formatPlaybackSpeed(2f))
    }
}

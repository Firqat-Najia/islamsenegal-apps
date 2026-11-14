package com.islamsenegal.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ResumePlaybackDecisionsTest {
    @Test
    fun firstPeriodStartsAtSavedResumablePosition() {
        assertEquals(
            240_000L,
            resumeStartPositionMs(started = false, "42") { id ->
                assertEquals(42, id)
                240_000L
            },
        )
        assertEquals(0L, resumeStartPositionMs(started = false, "42") { 0L })
    }

    @Test
    fun laterPeriodsAndRepeatsStartAtZeroWithoutLookup() {
        var reads = 0
        repeat(3) {
            assertEquals(
                0L,
                resumeStartPositionMs(started = true, "42") {
                    reads++
                    240_000L
                },
            )
        }
        assertEquals(0, reads)
    }

    @Test
    fun invalidIdsStartAtZeroWithoutLookup() {
        for (id in listOf("", "not-an-id", "2147483648")) {
            var reads = 0
            assertEquals(
                0L,
                resumeStartPositionMs(started = false, id) {
                    reads++
                    240_000L
                },
            )
            assertEquals(0, reads)
        }
    }

    @Test
    fun lookupErrorStartsAtZero() {
        assertEquals(0L, resumeStartPositionMs(started = false, "42") { error("Database unavailable") })
    }

    @Test
    fun discontinuityIsEmittedOnlyWithinTheSameMediaItem() {
        assertTrue(shouldEmitPositionDiscontinuity(0, 0))
        assertTrue(shouldEmitPositionDiscontinuity(2, 2))
        assertFalse(shouldEmitPositionDiscontinuity(0, 1))
        assertFalse(shouldEmitPositionDiscontinuity(1, 0))
    }
}

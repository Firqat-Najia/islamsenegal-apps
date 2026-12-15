package com.islamsenegal.player

import kotlin.test.Test
import kotlin.test.assertEquals

class UpcomingTracksTest {
    @Test
    fun upcomingTracksStartAfterTheCurrentQueuePosition() {
        assertEquals(listOf(2, 3), upcomingTrackIndices(4, 1, RepeatMode.OFF))
        assertEquals(emptyList(), upcomingTrackIndices(4, 3, RepeatMode.OFF))
        assertEquals(emptyList(), upcomingTrackIndices(4, -1, RepeatMode.OFF))
        assertEquals(emptyList(), upcomingTrackIndices(0, 0, RepeatMode.OFF))
    }

    @Test
    fun repeatAllShowsOnePassOfOtherTracksInPlaybackOrder() {
        assertEquals(listOf(2, 3, 0), upcomingTrackIndices(4, 1, RepeatMode.ALL))
        assertEquals(listOf(0, 1, 2), upcomingTrackIndices(4, 3, RepeatMode.ALL))
        assertEquals(emptyList(), upcomingTrackIndices(1, 0, RepeatMode.ALL))
    }

    @Test
    fun repeatOneHasNoUpcomingTracks() {
        assertEquals(emptyList(), upcomingTrackIndices(4, 1, RepeatMode.ONE))
    }
}

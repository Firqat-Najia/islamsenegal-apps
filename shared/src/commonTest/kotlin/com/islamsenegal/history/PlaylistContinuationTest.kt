package com.islamsenegal.history

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.db.ListeningHistory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaylistContinuationTest {
    private val tracks = (1..4).map { AudioTrack(id = it) }

    @Test
    fun resumesMostRecentlyListenedPlaylistTrack() {
        val history = history(entry(1, listenedAt = 1, positionMs = 30_000), entry(3, listenedAt = 2, positionMs = 60_000))
        assertEquals(2, playlistContinuationIndex(tracks, history))
    }

    @Test
    fun continuesForwardToUnlistenedTrackOrLaterCheckpoint() {
        val first = entry(1, listenedAt = 3, completed = 1)
        val second = entry(2, listenedAt = 1, completed = 1)
        assertEquals(2, playlistContinuationIndex(tracks, history(first, second)))
        assertEquals(1, playlistContinuationIndex(tracks, history(first, second.copy(positionMs = 20_000))))
        assertEquals(1, playlistContinuationIndex(tracks, history(first, second.copy(completed = 0))))
    }

    @Test
    fun keepsAnUnfinishedShortTrackSelectedWithoutAResumePoint() {
        val short = entry(1, listenedAt = 1).copy(durationMs = 71_594)
        assertEquals(0, playlistContinuationIndex(tracks, history(short)))
        assertEquals(1, playlistContinuationIndex(tracks, history(short.copy(completed = 1))))
    }

    @Test
    fun retainsDefaultActionWhenStartingOrAtTheEnd() {
        assertNull(playlistContinuationIndex(tracks, history(entry(100, listenedAt = 1))))
        assertNull(playlistContinuationIndex(tracks, history(entry(4, listenedAt = 1, completed = 1))))
    }

    private fun history(vararg entries: ListeningHistory) = entries.associateBy { it.trackId }

    private fun entry(
        id: Long,
        listenedAt: Long,
        positionMs: Long = 0,
        completed: Long = 0,
    ) = ListeningHistory(id, "Track $id", "", null, listenedAt, positionMs, 600_000, completed)
}

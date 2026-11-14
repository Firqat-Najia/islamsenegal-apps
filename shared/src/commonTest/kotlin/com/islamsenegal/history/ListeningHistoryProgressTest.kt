package com.islamsenegal.history

import com.islamsenegal.db.IslamSenegalDatabase
import com.islamsenegal.player.PlayerTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ListeningHistoryProgressTest {
    @Test
    fun progressUsesTheRepositoryResumableRule() {
        val driver = historyTestDriver()
        try {
            val database = IslamSenegalDatabase(driver)
            val repository = ListeningHistoryRepository(database)
            repository.record(PlayerTrack(1, "Track", "Speaker", "https://example.com/audio.mp3", null), 1)

            fun progress() =
                database.islamSenegalQueries
                    .selectHistory()
                    .executeAsOne()
                    .resumeProgress()

            assertNull(progress())
            for ((position, duration) in listOf(0L to 180_000L, 60_000L to 119_999L, 150_000L to 180_000L, 180_000L to 180_000L)) {
                repository.savePosition(1, position, duration)
                assertNull(progress())
            }
            repository.savePosition(1, 60_000, 120_000)
            assertEquals(ListeningHistoryProgress(0.5f, 1), progress())
            repository.savePosition(1, 149_999, 180_000)
            assertEquals(149_999f / 180_000, progress()?.fraction)
            assertEquals(1, progress()?.minutesLeft)
            repository.savePosition(1, 60_000, 780_001)
            assertEquals(13, progress()?.minutesLeft)
            repository.savePosition(1, 60_000, 780_000)
            assertEquals(12, progress()?.minutesLeft)
        } finally {
            driver.close()
        }
    }
}

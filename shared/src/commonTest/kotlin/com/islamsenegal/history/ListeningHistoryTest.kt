package com.islamsenegal.history

import app.cash.sqldelight.db.SqlDriver
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.db.IslamSenegalDatabase
import com.islamsenegal.player.PlaybackObservation
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.toPlayerTrack
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

expect fun historyTestDriver(): SqlDriver

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ListeningHistoryTest {
    @Test
    fun recordsOnlyAfterTenSecondsOfPlayback() =
        runTest {
            scenario {
                start()
                advance(9000, 9000)
                assertTrue(rows().isEmpty())
                advance(1000, 10_000)
                assertEquals(listOf(1L), rows().map { it.trackId })
                assertEquals(10_000, rows().single().listenedAt)
            }
        }

    @Test
    fun pausedBufferingAndStalledTimeDoNotCountButResumedPlaybackAddsUp() =
        runTest {
            scenario {
                start()
                advance(4000, 4000)
                advance(0, 4000, playing = false)
                advance(60_000, 4000, playing = false)
                advance(0, 4000)
                advance(60_000, 4000)
                advance(5000, 9000)
                assertTrue(rows().isEmpty())
                advance(1000, 10_000)
                assertEquals(1, rows().size)
            }
        }

    @Test
    fun seeksDoNotCountAndSeekingToEndDoesNotQualifyAShortTrack() =
        runTest {
            scenario {
                start(duration = 8000)
                advance(500, 500)
                advance(20_000, 8000, discontinuity = true)
                advance(0, 8000, playing = false, completed = true)
                assertTrue(rows().isEmpty())
                start(duration = 60_000)
                advance(4000, 4000)
                advance(30_000, 40_000, discontinuity = true)
                advance(5000, 45_000)
                assertTrue(rows().isEmpty())
                advance(1000, 46_000)
                assertEquals(1, rows().size)
            }
        }

    @Test
    fun seekingNearEndThenFinishingDoesNotQualifyWithLessThanTenSecondsOfPlayback() =
        runTest {
            scenario {
                start(duration = 60_000)
                advance(500, 500)
                advance(0, 59_500, discontinuity = true)
                advance(500, 60_000, playing = false, completed = true)
                assertTrue(rows().isEmpty())
            }
        }

    @Test
    fun tenSecondsOfPlaybackAfterASeekQualifies() =
        runTest {
            scenario {
                start(duration = 60_000)
                advance(0, 40_000, discontinuity = true)
                advance(9000, 49_000)
                assertTrue(rows().isEmpty())
                advance(1000, 50_000)
                assertEquals(listOf(1L), rows().map { it.trackId })
            }
        }

    @Test
    fun shortTrackFinishingThroughPlaybackQualifiesIncludingBeforeAutoplay() =
        runTest {
            scenario {
                start(duration = 250)
                advance(250, 250, playing = false, completed = true)
                start(track(2), duration = 8000)
                advance(7750, 7750)
                advance(250, 8000, completed = true)
                start(track(3))
                assertEquals(listOf(2L, 1L), rows().map { it.trackId })
                advance(10_000, 10_000)
                assertEquals(listOf(3L, 2L, 1L), rows().map { it.trackId })
            }
        }

    @Test
    fun shortTrackCompletesAfterANewOccurrenceDiscontinuity() =
        runTest {
            scenario {
                start(duration = 8000, discontinuity = true)
                advance(7750, 7750)
                advance(250, 8000, playing = false, completed = true)
                assertEquals(listOf(1L), rows().map { it.trackId })
            }
        }

    @Test
    fun shortCompletionCanArriveAfterTheFinalPositionAndStoppedState() =
        runTest {
            scenario {
                start(duration = 8000)
                advance(7750, 7750)
                advance(250, 8000, playing = false)
                advance(0, 8000, playing = false, completed = true)
                assertEquals(listOf(1L), rows().map { it.trackId })
            }
        }

    @Test
    fun completionQualifiesWhenCountedPlaybackIsJustBelowTenSeconds() =
        runTest {
            scenario {
                for ((index, duration) in listOf(10_000L, 10_250L, 60_000L).withIndex()) {
                    start(track(index + 1), duration = duration)
                    advance(0, 250)
                    advance(9750, duration, playing = false)
                    assertEquals(index, rows().size)
                    advance(0, duration, playing = false, completed = true)
                    assertEquals(index + 1, rows().size)
                }
            }
        }

    @Test
    fun seekingToEndDoesNotQualifyATrackAtOrAboveTenSeconds() =
        runTest {
            scenario {
                for (duration in listOf(10_000L, 10_250L, 60_000L)) {
                    start(duration = duration)
                    advance(500, 500)
                    advance(0, duration, discontinuity = true)
                    advance(0, duration, playing = false, completed = true)
                    assertTrue(rows().isEmpty())
                }
            }
        }

    @Test
    fun retryWithinAnOccurrencePreservesPlaybackTimeAndDoesNotRecordTwice() =
        runTest {
            scenario {
                start()
                advance(6000, 6000)
                advance(0, 6000, playing = false)
                advance(0, 0, discontinuity = true)
                advance(0, 6000, discontinuity = true)
                advance(4000, 10_000)
                assertEquals(listOf(1L), rows().map { it.trackId })
                repository.remove(1)
                advance(0, 0, discontinuity = true)
                advance(0, 10_000, discontinuity = true)
                advance(10_000, 20_000)
                assertTrue(rows().isEmpty())
            }
        }

    @Test
    fun queueTransitionsAndSameTrackRepeatsStartNewOccurrences() =
        runTest {
            scenario {
                start()
                advance(6000, 6000)
                start(track(2))
                advance(4000, 4000)
                assertTrue(rows().isEmpty())
                advance(6000, 10_000)
                start()
                advance(10_000, 10_000)
                start(track(2).copy(title = "Updated", artist = "New speaker", artworkUrl = "new.jpg"))
                advance(10_000, 10_000)
                assertEquals(listOf(2L, 1L), rows().map { it.trackId })
                assertEquals("Updated", rows().first().title)
                assertEquals("New speaker", rows().first().speaker)
                assertEquals("new.jpg", rows().first().artworkUrl)
                val listenedAt = rows().first().listenedAt
                start(track(2))
                advance(10_000, 10_000)
                assertTrue(rows().first().listenedAt > listenedAt)
            }
        }

    @Test
    fun downloadsRecordAndIdZeroIsSkipped() =
        runTest {
            scenario {
                start(track(0))
                advance(10_000, 10_000)
                assertTrue(rows().isEmpty())
                start(track(4).copy(audioUrl = "/private/download.mp3"))
                advance(10_000, 10_000)
                assertEquals(listOf(4L), rows().map { it.trackId })
            }
        }

    @Test
    fun removalAndClearDoNotRecreateRowsUntilAnotherOccurrenceQualifies() =
        runTest {
            scenario {
                start()
                advance(10_000, 10_000)
                repository.remove(1)
                advance(10_000, 20_000)
                assertTrue(rows().isEmpty())
                start()
                advance(10_000, 10_000)
                repository.record(track(2), now)
                repository.remove(2)
                assertEquals(listOf(1L), rows().map { it.trackId })
                repository.clear()
                advance(10_000, 20_000)
                assertTrue(rows().isEmpty())
                start()
                advance(10_000, 10_000)
                assertEquals(1, rows().size)
            }
        }

    @Test
    fun retainsFiveHundredDistinctTracksWithStableTieOrderAndRefreshesReplay() =
        runTest {
            scenario {
                for (id in 1..501) repository.record(track(id), 123)
                assertEquals(500, rows().size)
                assertEquals(501L, rows().first().trackId)
                assertEquals(2L, rows().last().trackId)
                repository.record(track(2).copy(title = "Refreshed"), 123)
                assertEquals(500, rows().size)
                assertEquals(2L, rows().first().trackId)
                assertEquals("Refreshed", rows().first().title)
            }
        }

    private suspend fun TestScope.scenario(block: suspend Harness.() -> Unit) {
        val driver = historyTestDriver()
        try {
            Harness(this, ListeningHistoryRepository(IslamSenegalDatabase(driver))).block()
        } finally {
            driver.close()
        }
    }

    @Test
    fun replayUsesDownloadWithoutCatalogueEvenWhenOffline() =
        runTest {
            scenario {
                repository.record(track(1), 123)
                download = track(1).copy(audioUrl = "/downloads/1.mp3")
                offline = true
                assertNull(replay())
                assertEquals(0, lookups)
                assertEquals(listOf(download), loaded)
                assertEquals("Track 1", rows().single().title)
            }
        }

    @Test
    fun missingLocalFileFallsBackToCatalogueAndSingleTrackPlayback() =
        runTest {
            scenario {
                download = track(1).copy(audioUrl = "/missing.mp3")
                localFileExists = false
                assertNull(replay())
                assertEquals(1, lookups)
                assertEquals(listOf("https://audio/1"), loaded.map { it.audioUrl })
            }
        }

    @Test
    fun offlineReplayKeepsSavedRowAndCanRetryOnline() =
        runTest {
            scenario {
                repository.record(track(1), 123)
                offline = true
                assertEquals(HistoryReplayError.NEEDS_CONNECTION, replay())
                assertTrue(loaded.isEmpty())
                assertEquals("Speaker", rows().single().speaker)
                offline = false
                assertNull(replay())
                assertEquals(1, loaded.size)
                repository.remove(1)
                assertTrue(rows().isEmpty())
            }
        }

    @Test
    fun onlyConfirmedNotFoundIsUnavailableAndRowStaysRemovable() =
        runTest {
            scenario {
                repository.record(track(1), 123)
                status = HttpStatusCode.NotFound
                assertEquals(HistoryReplayError.UNAVAILABLE, replay())
                assertTrue(loaded.isEmpty())
                assertEquals("Track 1", rows().single().title)
                repository.remove(1)
                assertTrue(rows().isEmpty())
            }
        }

    @Test
    fun transientServiceAndMalformedResponsesKeepRowAndAllowRetry() =
        runTest {
            scenario {
                repository.record(track(1), 123)
                for (failure in listOf(HttpStatusCode.InternalServerError, HttpStatusCode.ServiceUnavailable, HttpStatusCode.Forbidden)) {
                    status = failure
                    assertEquals(HistoryReplayError.TEMPORARY, replay())
                    assertEquals("Track 1", rows().single().title)
                }
                status = HttpStatusCode.OK
                body = "invalid json"
                assertEquals(HistoryReplayError.TEMPORARY, replay())
                body = trackJson
                assertNull(replay())
                assertEquals(1, loaded.size)
                repository.remove(1)
                assertTrue(rows().isEmpty())
            }
        }

    @Test
    fun cancelledReplayDoesNotLoadTrackOrReportAnError() =
        runTest {
            val replay =
                HistoryReplay(
                    getDownload = { throw CancellationException() },
                    fileExists = { true },
                    fetchTrack = { error("Unexpected lookup") },
                    loadTrack = { error("Unexpected playback") },
                )
            assertFailsWith<CancellationException> { replay.play(1) }
        }

    private class Harness(
        val scope: TestScope,
        val repository: ListeningHistoryRepository,
    ) {
        var now = 0L
        private var occurrence = 0L
        private var current = track(1)
        private var duration = 60_000L
        private val events = MutableSharedFlow<PlaybackObservation>(extraBufferCapacity = 64)
        var download: PlayerTrack? = null
        var localFileExists = true
        var offline = false
        var status = HttpStatusCode.OK
        val trackJson = """{"id":1,"title":"Track 1","audio_url":"https://audio/1"}"""
        var body = trackJson
        var lookups = 0
        val loaded = mutableListOf<PlayerTrack>()

        suspend fun replay(): HistoryReplayError? {
            val client =
                HttpClient(
                    MockEngine {
                        lookups++
                        if (offline) throw IOException("Offline")
                        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                    },
                ) { install(ContentNegotiation) { json() } }
            try {
                val tracks = TrackRepository(IslamSenegalApi(client))
                return HistoryReplay(
                    getDownload = { download },
                    fileExists = { localFileExists },
                    fetchTrack = { tracks.getTrack(it).toPlayerTrack() },
                    loadTrack = { loaded.add(it) },
                ).play(1)
            } finally {
                client.close()
            }
        }

        suspend fun rows() = repository.observe().first()

        init {
            ListeningHistoryRecorder(repository::record, { now }, { now }).start(events, scope.backgroundScope)
            scope.runCurrent()
        }

        suspend fun start(
            track: PlayerTrack = track(1),
            duration: Long = 60_000,
            discontinuity: Boolean = false,
        ) {
            current = track
            this.duration = duration
            occurrence++
            advance(0, 0, discontinuity = discontinuity)
        }

        suspend fun advance(
            elapsed: Long,
            position: Long,
            playing: Boolean = true,
            discontinuity: Boolean = false,
            completed: Boolean = false,
        ) {
            now += elapsed
            events.emit(
                PlaybackObservation(occurrence, current, position, duration, playing, discontinuity = discontinuity, completed = completed),
            )
            scope.runCurrent()
        }
    }

    companion object {
        private fun track(id: Int) = PlayerTrack(id, "Track $id", "Speaker", "https://audio/$id", null)
    }
}

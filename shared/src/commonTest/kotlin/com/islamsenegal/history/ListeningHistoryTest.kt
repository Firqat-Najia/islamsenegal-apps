package com.islamsenegal.history

import app.cash.sqldelight.db.SqlDriver
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.data.repository.FavoriteRepository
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
import kotlinx.coroutines.CompletableDeferred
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
    fun pausingAShortTrackKeepsItUnfinishedUntilItEnds() =
        runTest {
            scenario {
                start(duration = 71_594)
                advance(15_000, 15_000)
                advance(0, 15_000, playing = false)
                assertEquals(0, rows().single().positionMs)
                assertEquals(0, rows().single().completed)
                advance(0, 15_000)
                advance(56_594, 71_594, playing = false, completed = true)
                assertEquals(1, rows().single().completed)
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
                assertTrue(rows().all { it.completed == 1L })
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
                start(track(2).copy(title = "Updated", artist = "New speaker", artworkUrl = "https://cdn.example/new.jpg"))
                advance(10_000, 10_000)
                assertEquals(listOf(2L, 1L), rows().map { it.trackId })
                assertEquals("Updated", rows().first().title)
                assertEquals("New speaker", rows().first().speaker)
                assertEquals("https://cdn.example/new.jpg", rows().first().artworkUrl)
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
                start(track(4).copy(localFilePath = "/private/download.mp3"))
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

    @Test
    fun pauseAndSeekSaveTheCurrentPositionWithoutChangingHistoryOrder() =
        runTest {
            scenario {
                start(duration = 600_000)
                advance(10_000, 10_000)
                advance(1000, 11_000)
                advance(234, 11_234, playing = false)
                assertEquals(11_234, rows().single().positionMs)
                assertEquals(600_000, rows().single().durationMs)
                assertEquals(10_000, rows().single().listenedAt)
                advance(0, 90_000, playing = false, discontinuity = true)
                assertEquals(90_000, repository.resumePosition(1))
            }
        }

    @Test
    fun savesEveryFifteenSecondsWhilePlaying() =
        runTest {
            scenario {
                start(duration = 600_000)
                advance(10_000, 10_000)
                advance(4999, 14_999)
                assertEquals(0, rows().single().positionMs)
                advance(1, 15_000)
                assertEquals(15_000, rows().single().positionMs)
                advance(14_999, 29_999)
                assertEquals(15_000, rows().single().positionMs)
                advance(1, 30_000)
                assertEquals(30_000, rows().single().positionMs)
            }
        }

    @Test
    fun occurrenceChangeSavesThePreviousTracksLastSampleAndResumesTheNewTrack() =
        runTest {
            scenario {
                repository.record(track(2), 0)
                repository.savePosition(2, 90_000, 600_000)
                start(duration = 600_000)
                advance(10_000, 10_000)
                advance(2000, 12_000)
                start(track(2), duration = 0)
                assertEquals(12_000, repository.resumePosition(1))
                assertEquals(90_000, repository.resumePosition(2))
                assertEquals(listOf(90_000L), seeks)
                advance(0, 90_000, discontinuity = true, duration = 600_000)
                advance(1000, 91_000)
                advance(0, 91_000, playing = false)
                assertEquals(91_000, repository.resumePosition(2))
            }
        }

    @Test
    fun accidentalPlayAndIdZeroNeverSaveOrResume() =
        runTest {
            scenario {
                start(duration = 600_000)
                advance(9000, 9000)
                advance(0, 90_000, discontinuity = true)
                advance(0, 90_000, playing = false)
                start(track(0), duration = 600_000)
                advance(20_000, 20_000)
                advance(0, 20_000, playing = false)
                start(track(2), duration = 600_000)
                assertTrue(rows().isEmpty())
                assertTrue(seeks.isEmpty())
            }
        }

    @Test
    fun twoMinuteMinimumAndThirtySecondRemainingBoundaryAreExact() =
        runTest {
            scenario {
                val cases =
                    listOf(
                        Triple(119_999L, 60_000L, 0L),
                        Triple(120_000L, 89_999L, 89_999L),
                        Triple(120_000L, 90_000L, 0L),
                        Triple(120_000L, 90_001L, 0L),
                    )
                for ((index, values) in cases.withIndex()) {
                    val (duration, position, expected) = values
                    start(track(index + 1), duration)
                    advance(10_000, 10_000)
                    advance(0, position, discontinuity = true)
                    advance(0, position, playing = false)
                    assertEquals(expected, repository.resumePosition(index + 1))
                    assertEquals(expected, rows().first().positionMs)
                }
            }
        }

    @Test
    fun completionResetsPositionIncludingBeforeSameTrackRepeat() =
        runTest {
            scenario {
                start(duration = 600_000)
                advance(15_000, 15_000)
                assertEquals(15_000, repository.resumePosition(1))
                advance(585_000, 600_000, completed = true)
                assertEquals(0, rows().single().positionMs)
                start(duration = 600_000)
                assertTrue(seeks.isEmpty())
            }
        }

    @Test
    fun removalClearAndPruningDropPositionsAndUpdatesCannotRecreateThem() =
        runTest {
            scenario {
                for (id in 1..501) {
                    repository.record(track(id), 123)
                    repository.savePosition(id, 90_000, 600_000)
                }
                assertEquals(0, repository.resumePosition(1))
                assertEquals(90_000, repository.resumePosition(2))
                repository.remove(2)
                repository.savePosition(2, 100_000, 600_000)
                assertEquals(0, repository.resumePosition(2))
                repository.clear()
                repository.savePosition(3, 100_000, 600_000)
                assertTrue(rows().isEmpty())
                start(track(3), duration = 600_000)
                assertTrue(seeks.isEmpty())
            }
        }

    @Test
    fun realControllerLoadSeekProgressPauseSequencePreservesAndRefreshesSavedPosition() =
        runTest {
            scenario {
                // Android emits the landing discontinuity; iOS also emits the pre-seek position.
                for (id in 1..2) {
                    repository.record(track(id), 0)
                    repository.savePosition(id, 240_000, 600_000)
                    start(track(id).copy(title = "Refreshed"), duration = 0)
                    assertEquals(240_000, repository.resumePosition(id))
                    assertEquals(240_000, seeks.last())
                    advance(0, 0, playing = false)
                    if (id == 2) advance(0, 0, playing = false, discontinuity = true)
                    assertEquals(240_000, repository.resumePosition(id))
                    advance(0, 240_000, discontinuity = true, duration = 600_000)
                    advance(10_000, 250_000)
                    // The ten-second metadata refresh must not replace the row and erase its position.
                    assertEquals("Refreshed", rows().first().title)
                    assertEquals(240_000, repository.resumePosition(id))
                    advance(5000, 255_000)
                    assertEquals(255_000, repository.resumePosition(id))
                    advance(1234, 256_234)
                    advance(0, 256_234, playing = false)
                    assertEquals(256_234, repository.resumePosition(id))
                }
            }
        }

    @Test
    fun sameTrackNewOccurrenceResumesButPauseAndPlayDoNotSeekAgain() =
        runTest {
            scenario {
                start(duration = 600_000)
                advance(12_000, 12_000)
                advance(0, 12_000, playing = false)
                advance(0, 12_000)
                assertTrue(seeks.isEmpty())
                start(duration = 600_000)
                assertEquals(listOf(12_000L), seeks)
                advance(0, 12_000, discontinuity = true)
                advance(1000, 13_000)
                advance(0, 13_000, playing = false)
                assertEquals(13_000, repository.resumePosition(1))
            }
        }

    @Test
    fun historyReplayUsesTheSameOccurrenceResumeSeamAsSingleTrackAndQueuePlayback() =
        runTest {
            scenario {
                repository.record(track(1), 0)
                repository.savePosition(1, 120_000, 600_000)
                assertNull(replay())
                assertEquals(listOf(120_000L), seeks)
                assertEquals(120_000, repository.resumePosition(1))
                advance(0, 120_000, discontinuity = true, duration = 600_000)
                advance(1000, 121_000)
                advance(0, 121_000, playing = false)
                assertEquals(121_000, repository.resumePosition(1))
            }
        }

    @Test
    fun platformPrepositionedOccurrenceStillSavesAfterResumeAndStartsOverWhenCompleted() =
        runTest {
            scenario {
                repository.record(track(1), 0)
                repository.savePosition(1, 120_000, 600_000)
                start(duration = 0, position = 120_000)
                assertTrue(seeks.isEmpty())
                assertEquals(120_000, repository.resumePosition(1))
                advance(1000, 121_000, duration = 600_000)
                advance(0, 121_000, playing = false)
                assertEquals(121_000, repository.resumePosition(1))
                advance(0, 600_000, playing = false, completed = true)
                // A preloaded platform timeline can still contain the position from before completion.
                start(duration = 600_000, position = 121_000)
                assertEquals(0, seeks.last())
                assertEquals(0, repository.resumePosition(1))
            }
        }

    @Test
    fun media3CrossItemSeekTransitionsWithoutACrossItemDiscontinuitySample() =
        runTest {
            scenario {
                repository.record(track(1), 0)
                repository.record(track(2), 0)
                start(track(2), duration = 600_000)
                advance(0, 360_000, discontinuity = true)
                assertEquals(360_000, repository.resumePosition(2))
                // Media3's cross-item discontinuity is filtered; the first sample is the transition.
                start(track(1), duration = 600_000)
                assertEquals(360_000, repository.resumePosition(2))
                start(track(2), duration = 600_000, position = 360_000)
                assertEquals(360_000, repository.resumePosition(2))
                assertTrue(seeks.isEmpty())
            }
        }

    @Test
    fun prepositionedPlaybackAndRepeatAlreadyAdvancingFromZeroDoNotSeekBack() =
        runTest {
            scenario {
                for ((index, target) in listOf(120_000L, 120_000L, 0L, 0L).withIndex()) {
                    val id = index + 1
                    repository.record(track(id), 0)
                    repository.savePosition(id, target, 600_000)
                    start(track(id), duration = 600_000, position = target + if (index % 2 == 0) 0 else 43)
                    advance(250, target + 293)
                    advance(0, target + 293, playing = false)
                    assertEquals(target + 293, repository.resumePosition(id))
                }
                assertTrue(seeks.isEmpty())
            }
        }

    @Test
    fun offTargetResumeLandingOpensGateAndNextTrackSavesItsLastSample() =
        runTest {
            scenario {
                repository.record(track(1), 0)
                repository.savePosition(1, 240_000, 600_000)
                start(duration = 0)
                advance(0, 0, playing = false, discontinuity = true)
                advance(0, 235_000, playing = false, discontinuity = true, duration = 600_000)
                advance(250, 235_250)
                start(track(2))
                assertEquals(235_250, repository.resumePosition(1))
            }
        }

    @Test
    fun userScrubbingWhileLoadingReplacesResumeAndStillSavesOnPause() =
        runTest {
            scenario {
                repository.record(track(1), 0)
                repository.savePosition(1, 240_000, 600_000)
                start(duration = 0)
                // iOS queues the resume, then a user scrub overwrites pendingSeekMs before ready.
                advance(0, 0, playing = false, discontinuity = true)
                advance(0, 90_000, playing = false, discontinuity = true, duration = 600_000)
                advance(2000, 92_000)
                advance(0, 92_000, playing = false)
                assertEquals(92_000, repository.resumePosition(1))
            }
        }

    @Test
    fun interruptedResumeOrRetryFromZeroOpensGateOnFirstPlayingSample() =
        runTest {
            scenario {
                for (landing in listOf(0L, 235_000L)) {
                    repository.record(track(1), 0)
                    repository.savePosition(1, 240_000, 600_000)
                    start(duration = 0)
                    advance(0, 0, playing = false)
                    // No successful seek callback: either finished=false or a retry in the same occurrence.
                    advance(0, landing, duration = 600_000)
                    advance(2000, landing + 2000)
                    advance(0, landing + 2000, playing = false)
                    assertEquals(landing + 2000, repository.resumePosition(1))
                }
            }
        }

    @Test
    fun userSeekDuringSlowLookupKeepsItsTargetAndContinuesSaving() =
        runTest {
            scenario {
                for (id in 1..2) {
                    val lookup = CompletableDeferred<Unit>()
                    repository.record(track(id), 0)
                    repository.savePosition(id, 240_000, 600_000)
                    beforeResumeLookup = { lookup.await() }
                    start(track(id), duration = 0)
                    advance(0, 0, playing = false)
                    // iOS publishes the old position before the asynchronous seek lands.
                    if (id == 2) {
                        advance(0, 0, playing = false, discontinuity = true)
                        lookup.complete(Unit)
                        runCurrent()
                        assertTrue(seeks.isEmpty())
                        assertEquals(240_000, repository.resumePosition(id))
                    }
                    advance(0, 90_000, playing = false, discontinuity = true, duration = 600_000)
                    // A later ordinary sample must not hide the seek from the suspended lookup.
                    advance(0, 90_000, playing = false)
                    lookup.complete(Unit)
                    runCurrent()
                    assertTrue(seeks.isEmpty())
                    assertEquals(90_000, repository.resumePosition(id))
                    advance(15_000, 105_000)
                    assertEquals(105_000, repository.resumePosition(id))
                    advance(1000, 106_000, playing = false)
                    assertEquals(106_000, repository.resumePosition(id))
                }
            }
        }

    @Test
    fun initialLoadDiscontinuityDuringSlowLookupStillResumes() =
        runTest {
            scenario {
                val lookup = CompletableDeferred<Unit>()
                repository.record(track(1), 0)
                repository.savePosition(1, 240_000, 600_000)
                beforeResumeLookup = { lookup.await() }
                start(duration = 0)
                advance(0, 0, playing = false)
                lookup.complete(Unit)
                runCurrent()
                assertEquals(listOf(240_000L), seeks)
                assertEquals(240_000, repository.resumePosition(1))
            }
        }

    @Test
    fun slowLookupNeverSeeksTheNewerOccurrence() =
        runTest {
            scenario {
                val lookup = CompletableDeferred<Unit>()
                repository.record(track(1), 0)
                repository.savePosition(1, 240_000, 600_000)
                beforeResumeLookup = { if (it == 1) lookup.await() }
                start(duration = 0)
                start(track(2), duration = 600_000)
                lookup.complete(Unit)
                runCurrent()
                assertTrue(seeks.isEmpty())
            }
        }

    @Test
    fun pictureAddressesSavedByAnEarlierVersionAreCheckedWhenHistoryAndFavouritePlaylistsAreRead() =
        runTest {
            val driver = historyTestDriver()
            try {
                val database = IslamSenegalDatabase(driver)
                database.islamSenegalQueries.upsertHistory(1, "Old", "Speaker", "file:///sdcard/Pictures/a.jpg", 1)
                database.islamSenegalQueries.upsertHistory(2, "New", "Speaker", "https://cdn.example/b.jpg", 2)
                database.islamSenegalQueries.insertFavoritePlaylist(3, "Old", "/sdcard/Pictures/c.jpg")
                database.islamSenegalQueries.insertFavoritePlaylist(4, "New", "https://cdn.example/d.jpg")

                assertEquals(
                    mapOf(1L to null, 2L to "https://cdn.example/b.jpg"),
                    ListeningHistoryRepository(database).observe().first().associate { it.trackId to it.artworkUrl },
                )
                assertEquals(
                    mapOf(3L to null, 4L to "https://cdn.example/d.jpg"),
                    FavoriteRepository(database).getFavoritePlaylists().first().associate { it.id to it.coverUrl },
                )
            } finally {
                driver.close()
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
                download = track(1).copy(localFilePath = "/downloads/1.mp3")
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
                download = track(1).copy(localFilePath = "/missing.mp3")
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
        val seeks = mutableListOf<Long>()
        var beforeResumeLookup: suspend (Int) -> Unit = {}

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
                val result =
                    HistoryReplay(
                        getDownload = { download },
                        fileExists = { localFileExists },
                        fetchTrack = { tracks.getTrack(it).toPlayerTrack() },
                        loadTrack = {
                            loaded.add(it)
                            load(it, 0)
                        },
                    ).play(1)
                scope.runCurrent()
                return result
            } finally {
                client.close()
            }
        }

        suspend fun rows() = repository.observe().first()

        init {
            ListeningHistoryRecorder(repository::record, repository::markCompleted, { now }, { now }).start(events, scope.backgroundScope)
            ListeningPositionRecorder(
                {
                    beforeResumeLookup(it)
                    repository.resumePosition(it)
                },
                { repository.savePosition(it.track.id, it.positionMs, it.durationMs) },
                { seeks.add(it) },
                { now },
            ).start(events, scope.backgroundScope)
            scope.runCurrent()
        }

        private fun load(
            track: PlayerTrack,
            duration: Long,
        ) {
            current = track
            this.duration = duration
            occurrence++
            check(events.tryEmit(PlaybackObservation(occurrence, current, 0, duration, false, discontinuity = true)))
        }

        suspend fun start(
            track: PlayerTrack = track(1),
            duration: Long = 60_000,
            discontinuity: Boolean = true,
            position: Long = 0,
        ) {
            current = track
            this.duration = duration
            occurrence++
            advance(0, position, discontinuity = discontinuity)
        }

        suspend fun advance(
            elapsed: Long,
            position: Long,
            playing: Boolean = true,
            discontinuity: Boolean = false,
            completed: Boolean = false,
            duration: Long = this.duration,
        ) {
            now += elapsed
            this.duration = duration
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

package com.islamsenegal.desktop

import com.islamsenegal.player.PlaybackObservation
import com.islamsenegal.player.PlayerTrack
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopResumeTest {
    private val track = PlayerTrack(589, "Titre\nعنوان", "", "https://example.test/track.mp3", null)

    @Test
    fun relaunchUsesTheLatestPositionWrittenOnExit() =
        withPreferences { preferences ->
            val recording = DesktopResume(preferences)
            recording.observe(sample(2_000, playing = true))
            recording.observe(sample(43_000, playing = true))
            recording.write()

            assertEquals(ResumeCheckpoint(589, track.title, 43_000), DesktopResume(preferences).checkpoint.value)
        }

    @Test
    fun failureBeforePlaybackPreservesTheLastTrackAndCompletionClearsIt() =
        withPreferences { preferences ->
            val recording = DesktopResume(preferences)
            recording.observe(sample(43_000, playing = true))
            recording.observe(sample(43_000, playing = false))
            assertEquals(43_000L, DesktopResume(preferences).checkpoint.value?.positionMs)

            recording.observe(sample(0, playing = false).copy(occurrence = 2, track = track.copy(id = 590)))
            assertEquals(589, recording.checkpoint.value?.trackId)

            recording.observe(sample(100_000, playing = false).copy(completed = true))
            assertNull(DesktopResume(preferences).checkpoint.value)
        }

    @Test
    fun theFirstSecondsOfATrackDoNotOfferAResumeShortcut() =
        withPreferences { preferences ->
            val recording = DesktopResume(preferences)
            recording.observe(sample(800, playing = true))
            recording.observe(sample(800, playing = false))
            assertNull(recording.checkpoint.value)

            preferences.put("unfinished-track", "589\n800\n${track.title}")
            assertNull(DesktopResume(preferences).checkpoint.value)

            recording.observe(sample(60_000, playing = true))
            recording.observe(sample(2_000, playing = false))
            assertNull(DesktopResume(preferences).checkpoint.value)
        }

    @Test
    fun ignoresInvalidSavedValueAndForgetsOnlyTheRequestedTrack() =
        withPreferences { preferences ->
            preferences.put("unfinished-track", "broken")
            val recording = DesktopResume(preferences)
            assertNull(recording.checkpoint.value)
            recording.observe(sample(43_000, playing = true))
            recording.forget(590)
            assertEquals(589, recording.checkpoint.value?.trackId)
            recording.forget(589)
            assertNull(DesktopResume(preferences).checkpoint.value)
        }

    private fun sample(
        positionMs: Long,
        playing: Boolean,
    ) = PlaybackObservation(1, track, positionMs, 100_000, playing)

    private fun withPreferences(block: (Preferences) -> Unit) {
        val preferences = Preferences.userRoot().node("/islamsenegal-test/${UUID.randomUUID()}")
        try {
            block(preferences)
        } finally {
            preferences.removeNode()
            preferences.flush()
        }
    }
}

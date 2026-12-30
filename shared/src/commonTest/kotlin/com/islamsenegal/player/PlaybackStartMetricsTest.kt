package com.islamsenegal.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlaybackStartMetricsTest {
    private val original = "https://cdn/1.mp3"
    private val sd = "https://cdn/1_sd.mp3"

    @Test
    fun queueReplacementDiscardsPendingSourceUntilTheNewItemTransitionsAndPlays() {
        val events = mutableListOf<Map<String, String>>()
        val metrics = PlaybackStartMetrics({ _, params -> events.add(params) }) { "wifi" }
        metrics.selectSource(selectAudioSource("$original/old", "$sd/old", AudioQuality.STANDARD))
        metrics.selectSource(null)
        metrics.onIsPlaying(true)
        assertTrue(events.isEmpty())

        metrics.selectSource(selectAudioSource("$original/new", null, AudioQuality.HIGH))
        metrics.onIsPlaying(false)
        assertTrue(events.isEmpty())
        metrics.onIsPlaying(true)
        assertEquals(1, events.size)
        assertEquals("high", events.single()["requested_quality"])
        assertEquals("original", events.single()["actual_quality"])
    }

    @Test
    fun onlyActualFirstPlaybackCountsAcrossPausesBufferingAndSeeks() {
        val events = mutableListOf<Pair<String, Map<String, String>>>()
        var network = "wifi"
        val metrics = PlaybackStartMetrics({ name, params -> events.add(name to params) }) { network }
        metrics.selectSource(selectAudioSource(original, sd, AudioQuality.STANDARD))
        metrics.onIsPlaying(false)
        assertTrue(events.isEmpty())
        network = "cellular"
        metrics.onIsPlaying(true)
        repeat(3) {
            metrics.onIsPlaying(false)
            metrics.onIsPlaying(true)
        }
        assertEquals(
            listOf(
                "audio_playback_start" to
                    mapOf(
                        "network_type" to "cellular",
                        "requested_quality" to "standard",
                        "actual_quality" to "standard",
                        "source" to "stream",
                    ),
            ),
            events,
        )
    }

    @Test
    fun nextTrackAndRepeatCountAgainButUnplayedSelectionsDoNot() {
        val events = mutableListOf<Map<String, String>>()
        val metrics = PlaybackStartMetrics({ _, params -> events.add(params) }) { "wifi" }
        metrics.selectSource(selectAudioSource(original, sd, AudioQuality.STANDARD))
        metrics.selectSource(selectAudioSource(original, null, AudioQuality.STANDARD))
        metrics.onIsPlaying(true)
        assertEquals(1, events.size)
        assertEquals("original", events.single()["actual_quality"])
        repeat(2) {
            metrics.selectSource(selectAudioSource(original, sd, AudioQuality.HIGH))
            metrics.onIsPlaying(true)
        }
        assertEquals(3, events.size)
        assertEquals("high", events.last()["requested_quality"])
    }

    @Test
    fun localPlaybackIsDistinguishedFromStreaming() {
        val events = mutableListOf<Map<String, String>>()
        val metrics = PlaybackStartMetrics({ _, params -> events.add(params) }) { "offline" }
        metrics.selectSource(
            PlayerTrack(1, "", "", original, null, sdAudioUrl = sd, localFilePath = "/downloads/1.mp3").audioSource(AudioQuality.STANDARD),
        )
        metrics.onIsPlaying(true)
        assertEquals("offline", events.single()["actual_quality"])
        assertEquals("download", events.single()["source"])
    }
}

package com.islamsenegal.player

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Track
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AudioQualityTest {
    private val original = "https://cdn/1.mp3"
    private val sd = "https://cdn/1_sd.mp3"

    @Test
    fun standardUsesSdWhileHighUsesOriginal() {
        assertEquals(sd, selectAudioSource(original, sd, AudioQuality.STANDARD).url)
        assertEquals("standard", selectAudioSource(original, sd, AudioQuality.STANDARD).actualQuality)
        assertEquals(original, selectAudioSource(original, sd, AudioQuality.HIGH).url)
        assertEquals("original", selectAudioSource(original, sd, AudioQuality.HIGH).actualQuality)
    }

    @Test
    fun standardFallsBackWhenSdIsMissingOrBlank() {
        listOf(null, "", "   ").forEach { missing ->
            val source = selectAudioSource(original, missing, AudioQuality.STANDARD)
            assertEquals(original, source.url)
            assertEquals("original", source.actualQuality)
        }
    }

    @Test
    fun localFileWinsForBothQualityChoices() {
        AudioQuality.entries.forEach { quality ->
            listOf("/downloads/1.mp3", "file:///downloads/1.mp3").forEach { local ->
                val source = selectAudioSource(local, sd, quality)
                assertEquals(local, source.url)
                assertTrue(source.isLocal)
            }
        }
    }

    @Test
    fun apiModelsCarrySdThroughToPlayback() {
        val json = """{"id":1,"audio_url":"$original","sd_audio_url":"$sd"}"""
        val audio = Json.decodeFromString<AudioTrack>(json).toPlayerTrack()
        val playlist = Json.decodeFromString<Track>(json).toPlayerTrack()
        assertEquals(sd, audio.audioSource(AudioQuality.STANDARD).url)
        assertEquals(sd, playlist.audioSource(AudioQuality.STANDARD).url)
        assertEquals(original, playlist.audioSource(AudioQuality.HIGH).url)
        assertTrue(audio.copy(audioUrl = "/downloads/1.mp3").audioSource(AudioQuality.STANDARD).isLocal)
        assertEquals(null, Json.decodeFromString<AudioTrack>("{}").sdAudioUrl)
        assertEquals(null, Json.decodeFromString<Track>("""{"sd_audio_url":null}""").sdAudioUrl)
    }

    @Test
    fun qualityChangeUpdatesQueuedItemsWithoutReplacingCurrentItem() {
        val tracks = List(3) { AudioTrack(id = it, audioUrl = original, sdAudioUrl = sd).toPlayerTrack() }
        val updates = queuedSourceUpdates(tracks, currentIndex = 1, quality = AudioQuality.HIGH)
        assertEquals(setOf(0, 2), updates.keys)
        assertFalse(1 in updates)
        assertTrue(updates.values.all { it.url == original })
        assertTrue(queuedSourceUpdates(tracks, currentIndex = 0, quality = AudioQuality.STANDARD).values.all { it.url == sd })
    }
}

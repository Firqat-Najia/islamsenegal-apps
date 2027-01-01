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
    fun downloadedFileWinsForBothQualityChoices() {
        val local = "/downloads/1.mp3"
        val track = AudioTrack(id = 1, audioUrl = original, sdAudioUrl = sd).toPlayerTrack(localFilePath = local)

        AudioQuality.entries.forEach { quality ->
            val source = track.audioSource(quality)
            assertEquals(local, source.url)
            assertTrue(source.isLocal)
        }
    }

    @Test
    fun onlyADownloadIsAnOfflineSource() {
        AudioQuality.entries.forEach { quality ->
            listOf("/downloads/1.mp3", "file:///downloads/1.mp3").forEach { path ->
                val source = selectAudioSource(path, path, quality)
                assertEquals("", source.url)
                assertFalse(source.isLocal)
            }
        }
    }

    @Test
    fun catalogueTrackUsesItsDownloadForEitherQuality() {
        val track = AudioTrack(id = 42, audioUrl = original, sdAudioUrl = sd).toPlayerTrack()
        val local = "/downloads/track_42.mp3"
        val downloads = mapOf(42 to local)

        AudioQuality.entries.forEach { quality ->
            val source = track.audioSource(quality, downloads::get)
            assertEquals(local, source.url)
            assertTrue(source.isLocal)
            assertEquals(quality, source.requestedQuality)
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
        assertTrue(audio.copy(localFilePath = "/downloads/1.mp3").audioSource(AudioQuality.STANDARD).isLocal)
        assertEquals(null, Json.decodeFromString<AudioTrack>("{}").sdAudioUrl)
        assertEquals(null, Json.decodeFromString<Track>("""{"sd_audio_url":null}""").sdAudioUrl)
    }

    @Test
    fun missingDownloadFileFallsBackToStream() {
        val local = "/downloads/1.mp3"
        val track = AudioTrack(id = 1, audioUrl = original, sdAudioUrl = sd).toPlayerTrack(localFilePath = local)

        val standard = track.audioSource(AudioQuality.STANDARD, fileExists = { false })
        assertEquals(sd, standard.url)
        assertFalse(standard.isLocal)

        val high = track.audioSource(AudioQuality.HIGH, fileExists = { false })
        assertEquals(original, high.url)
        assertFalse(high.isLocal)

        val queued = queuedSourceUpdates(listOf(track), currentIndex = -1, AudioQuality.STANDARD, { null }, fileExists = { false })
        assertEquals(sd, queued.getValue(0).url)

        val present = track.audioSource(AudioQuality.STANDARD, fileExists = { it == local })
        assertEquals(local, present.url)
        assertTrue(present.isLocal)
    }

    @Test
    fun qualityChangeUpdatesQueuedItemsWithoutReplacingCurrentItem() {
        val tracks = List(3) { AudioTrack(id = it, audioUrl = original, sdAudioUrl = sd).toPlayerTrack() }
        val local = "/downloads/track_2.mp3"
        val downloads = mapOf(2 to local)
        val updates = queuedSourceUpdates(tracks, currentIndex = 1, AudioQuality.HIGH, downloads::get, fileExists = { true })
        assertEquals(setOf(0, 2), updates.keys)
        assertFalse(1 in updates)
        assertEquals(original, updates.getValue(0).url)
        assertEquals(local, updates.getValue(2).url)
        val standard = queuedSourceUpdates(tracks, currentIndex = 0, AudioQuality.STANDARD, downloads::get, fileExists = { true })
        assertEquals(sd, standard.getValue(1).url)
        assertEquals(local, standard.getValue(2).url)
    }
}

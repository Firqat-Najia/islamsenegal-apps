package com.islamsenegal.player

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Author
import com.islamsenegal.data.models.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayerModelsTest {
    @Test
    fun audioTrackMapsFieldsAndConvertsDurationToMillis() {
        val track =
            AudioTrack(
                id = 5,
                title = "Lecture",
                audioUrl = "https://cdn/5.mp3",
                duration = 90,
                author = Author(fullname = "Imam", photo = "https://cdn/imam.jpg"),
            )

        val playerTrack = track.toPlayerTrack()

        assertEquals(5, playerTrack.id)
        assertEquals("Lecture", playerTrack.title)
        assertEquals("Imam", playerTrack.artist)
        assertEquals("https://cdn/5.mp3", playerTrack.audioUrl)
        assertEquals("https://cdn/imam.jpg", playerTrack.artworkUrl)
        assertEquals(90_000L, playerTrack.durationMs)
    }

    @Test
    fun audioTrackPrefersLocalFileOverRemoteUrl() {
        val track = AudioTrack(id = 1, audioUrl = "https://cdn/1.mp3")

        assertEquals("/data/downloads/1.mp3", track.toPlayerTrack(localFilePath = "/data/downloads/1.mp3").audioUrl)
    }

    @Test
    fun audioTrackWithMissingFieldsFallsBackToDefaults() {
        val playerTrack = AudioTrack().toPlayerTrack()

        assertEquals(0, playerTrack.id)
        assertEquals("", playerTrack.title)
        assertEquals("", playerTrack.artist)
        assertEquals("", playerTrack.audioUrl)
        assertNull(playerTrack.artworkUrl)
        assertEquals(0L, playerTrack.durationMs)
    }

    @Test
    fun trackUsesFallbackArtworkWhenImageMissing() {
        val playerTrack = Track(id = 3).toPlayerTrack(fallbackArtwork = "https://cdn/playlist.jpg")

        assertEquals("https://cdn/playlist.jpg", playerTrack.artworkUrl)
    }
}

package com.islamsenegal.player

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Author
import com.islamsenegal.data.models.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayerModelsTest {
    @Test
    fun audioTrackMapsFieldsAndKeepsApiDurationInMillis() {
        val track =
            AudioTrack(
                id = 5,
                title = "Lecture",
                audioUrl = "https://cdn/5.mp3",
                duration = 90_000,
                description = "<p>Sermon</p>",
                author = Author(fullname = "Imam", photo = "https://cdn/imam.jpg"),
            )

        val playerTrack = track.toPlayerTrack()

        assertEquals(5, playerTrack.id)
        assertEquals("Lecture", playerTrack.title)
        assertEquals("Imam", playerTrack.artist)
        assertEquals("https://cdn/5.mp3", playerTrack.audioUrl)
        assertEquals("https://cdn/imam.jpg", playerTrack.artworkUrl)
        assertEquals(90_000L, playerTrack.durationMs)
        assertEquals("Sermon", playerTrack.description)
    }

    @Test
    fun audioTrackUsesOneOrSeveralAuthorsForArtistAndPrimaryPhotoForArtwork() {
        val primary = Author(fullname = "Imam", photo = "https://cdn/imam.jpg")
        val guest = Author(fullname = "Guest", photo = "https://cdn/guest.jpg")
        val track = AudioTrack(author = primary, authors = listOf(guest))

        assertEquals("Guest", track.toPlayerTrack().artist)
        assertEquals("https://cdn/imam.jpg", track.toPlayerTrack().artworkUrl)
        assertEquals("Imam, Guest", track.copy(authors = listOf(primary, guest)).toPlayerTrack().artist)
        assertEquals("Imam", track.copy(authors = emptyList()).toPlayerTrack().artist)
        assertEquals("https://cdn/track.jpg", track.copy(imageUrl = "https://cdn/track.jpg").toPlayerTrack().artworkUrl)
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

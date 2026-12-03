package com.islamsenegal.desktop

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.WrittenFatwa
import com.islamsenegal.data.models.WrittenFatwaThemeRef
import com.islamsenegal.player.PlaybackObservation
import com.islamsenegal.player.PlayerTrack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopLibraryTest {
    @Test
    fun savedAudioPlaylistsWrittenFatawaAndHistorySurviveReopeningTheDatabase() =
        runBlocking {
            val directory = Files.createTempDirectory("islam-senegal-library")
            val track = PlayerTrack(7, "Track", "Speaker", "https://example.test/track.mp3", null)
            val fatwa =
                WrittenFatwa(
                    id = 42,
                    title = "Question sur la prière",
                    question = "Comment rattraper une prière ?",
                    answer = "<p>Réponse détaillée.</p>",
                    reference = "Référence",
                    theme = WrittenFatwaThemeRef("Prière", "priere"),
                )
            try {
                DesktopLibrary.open(directory).use { library ->
                    assertTrue(library.persistent)
                    library.toggleTrack(AudioTrack(id = 7, title = track.title, audioUrl = track.audioUrl))
                    library.togglePlaylist(8, "Playlist", null)
                    library.toggleWrittenFatwa(fatwa)
                    library.history.record(track, 1_000)
                    library.observeProgress(PlaybackObservation(1, track, 50_000, 180_000, playing = true))
                }
                DesktopLibrary.open(directory).use { library ->
                    val savedTrack = library.tracks.first().single()
                    val savedPlaylist = library.playlists.first().single()
                    val savedFatwa = library.savedWrittenFatwa(42)
                    assertEquals(7L, savedTrack.id)
                    assertEquals(8L, savedPlaylist.id)
                    assertNotNull(savedFatwa)
                    assertEquals(fatwa.question, savedFatwa.question)
                    assertEquals(listOf(42), library.writtenFatawa.first().map { it.id })
                    val item = library.recentlyListened.first().single()
                    assertEquals(7L, item.trackId)
                    assertEquals(50_000L, item.positionMs)

                    library.removeTrack(7)
                    library.removePlaylist(8)
                    library.removeWrittenFatwa(42)
                    assertTrue(library.tracks.first().isEmpty())
                    assertTrue(library.playlists.first().isEmpty())
                    assertTrue(library.writtenFatawa.first().isEmpty())

                    library.restoreTrack(savedTrack)
                    library.restorePlaylist(savedPlaylist)
                    library.restoreWrittenFatwa(savedFatwa)
                    assertEquals(listOf(7L), library.tracks.first().map { it.id })
                    assertEquals(listOf(8L), library.playlists.first().map { it.id })
                    assertEquals(listOf(42), library.writtenFatawa.first().map { it.id })
                }
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun matchesFilterIgnoresAccentsAndArabicDiacritics() {
        assertTrue("Prière du vendredi".matchesFilter("priere"))
        assertTrue("Jeûne du Ramadan".matchesFilter("JEUNE"))
        assertTrue("سُورَةُ الْفَاتِحَةِ".matchesFilter("الفاتحة"))
        assertFalse("Prière du vendredi".matchesFilter("zakat"))
    }
}

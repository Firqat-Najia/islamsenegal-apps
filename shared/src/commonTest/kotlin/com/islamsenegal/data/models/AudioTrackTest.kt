package com.islamsenegal.data.models

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AudioTrackTest {
    private val primary = Author(id = 1, fullname = "Imam")
    private val guest = Author(id = 2, fullname = "Guest")

    @Test
    fun decodesTrackWithAuthors() {
        val track =
            Json.decodeFromString<AudioTrack>(
                """
                {
                  "id": 5,
                  "author": {"id": 1, "fullname": "Imam"},
                  "authors": [{"id": 1, "fullname": "Imam"}, {"id": 2, "fullname": "Guest"}]
                }
                """.trimIndent(),
            )

        assertEquals(primary, track.author)
        assertEquals(listOf(primary, guest), track.authors)
        assertEquals("Imam, Guest", track.authorDisplayName)
    }

    @Test
    fun decodesTrackWithoutAuthors() {
        val track = Json.decodeFromString<AudioTrack>("""{"author": {"id": 1, "fullname": "Imam"}}""")

        assertNull(track.authors)
        assertEquals("Imam", track.authorDisplayName)
    }

    @Test
    fun decodesTrackWithNullAuthors() {
        val track = Json.decodeFromString<AudioTrack>("""{"author": {"id": 1, "fullname": "Imam"}, "authors": null}""")

        assertNull(track.authors)
        assertEquals("Imam", track.authorDisplayName)
    }

    @Test
    fun displayNameUsesOneOrSeveralAuthorsInResponseOrder() {
        assertEquals("Guest", AudioTrack(author = primary, authors = listOf(guest)).authorDisplayName)
        assertEquals("Imam, Guest", AudioTrack(author = primary, authors = listOf(primary, guest)).authorDisplayName)
    }

    @Test
    fun displayNameFallsBackToPrimaryForEmptyAuthors() {
        assertEquals("Imam", AudioTrack(author = primary, authors = emptyList()).authorDisplayName)
        assertEquals("Imam", AudioTrack(author = primary, authors = listOf(Author(id = 2))).authorDisplayName)
    }

    @Test
    fun displayNameSkipsMissingNames() {
        assertEquals("Imam, Guest", AudioTrack(authors = listOf(primary, Author(), guest)).authorDisplayName)
    }

    @Test
    fun displayNameIsNullWithoutAuthors() {
        assertNull(AudioTrack().authorDisplayName)
    }
}

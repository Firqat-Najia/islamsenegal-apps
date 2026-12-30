package com.islamsenegal.data.models

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WebAddressTest {
    @Test
    fun keepsHttpsAddressesWithAHost() {
        listOf(
            "https://islam-sn.fra1.cdn.digitaloceanspaces.com/audios/2022/06/10/001-62a3d53bac090731981784.mp3",
            "https://app.islamsenegal.com/images/medium/2022/06/10/cover.jpg",
            "https://cdn.example",
            "https://cdn.example:8443/a.mp3?token=1#t=10",
            "https://user:secret@cdn.example/a.mp3",
            "https://[::1]:8443/a.mp3",
            "https://127.0.0.1/a.mp3",
            "https://cdn.example/a%20b/%2e%2e/%66ile.mp3",
            // File names reach the address as they are stored, so a space or an accent is not refused.
            "https://cdn.example/audios/récitation 1.mp3",
            "https://cdn.example/" + "a".repeat(1_000_000),
        ).forEach { assertEquals(it, webAddress(it)) }
    }

    @Test
    fun keepsPlainHttpOnlyForTheFixtureApiOfDebugBuilds() {
        listOf(
            "http://127.0.0.1:18764/media/7.mp3",
            "http://127.0.0.1:18764/media/85bd0c917c85a5e1.jpg",
            "http://127.0.0.1/a.mp3",
            "http://127.0.0.1",
            "http://127.0.0.1:80",
            "http://127.0.0.1:18764?a=1",
            "http://127.0.0.1:18764#t=10",
        ).forEach { assertEquals(it, webAddress(it)) }
    }

    @Test
    fun writesTheSchemeInLowerCase() {
        assertEquals("https://CDN.example/A.mp3", webAddress("HTTPS://CDN.example/A.mp3"))
        assertEquals("https://cdn.example/a.mp3", webAddress("hTtPs://cdn.example/a.mp3"))
        assertEquals("http://127.0.0.1:18764/a.mp3", webAddress("Http://127.0.0.1:18764/a.mp3"))
    }

    @Test
    fun refusesEveryOtherValue() {
        assertNull(webAddress(null))
        assertEquals(emptyList(), notWebAddresses.filter { webAddress(it) != null }.map { it.take(60) })
    }

    @Test
    fun decodesAnotherKindOfAddressAsMissingAndWritesAddressesBackUnchanged() {
        val playlist = PlaylistSummary(1, "t", "https://cdn.example/cover.jpg", 0)

        assertEquals(playlist, Json.decodeFromString(Json.encodeToString(playlist)))
        assertNull(Json.decodeFromString<Playlist>("""{"cover_url":null}""").coverUrl)
        assertNull(Json.decodeFromString<Playlist>("{}").coverUrl)
    }
}

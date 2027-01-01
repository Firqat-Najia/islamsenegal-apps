package com.islamsenegal.data.models

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal inline fun withPlainHttpFixture(block: () -> Unit) {
    val previous = plainHttpFixtureAllowed
    allowPlainHttpFixture()
    try {
        block()
    } finally {
        plainHttpFixtureAllowed = previous
    }
}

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
    fun refusesPlainHttpOnLoopbackByDefault() {
        assertNull(webAddress("http://127.0.0.1:18764/a.mp3"))
        assertNull(webAddress("http://127.0.0.1/a.mp3"))
        assertNull(webAddress("http://127.0.0.1"))
        assertNull(webAddress("Http://127.0.0.1:18764/a.mp3"))
        assertEquals("https://cdn.example/a.mp3", webAddress("https://cdn.example/a.mp3"))
        assertEquals("https://127.0.0.1/a.mp3", webAddress("https://127.0.0.1/a.mp3"))
    }

    @Test
    fun keepsPlainHttpOnlyForTheFixtureApiOfDebugBuilds() {
        withPlainHttpFixture {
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
    }

    @Test
    fun writesTheSchemeInLowerCase() {
        assertEquals("https://CDN.example/A.mp3", webAddress("HTTPS://CDN.example/A.mp3"))
        assertEquals("https://cdn.example/a.mp3", webAddress("hTtPs://cdn.example/a.mp3"))
        withPlainHttpFixture {
            assertEquals("http://127.0.0.1:18764/a.mp3", webAddress("Http://127.0.0.1:18764/a.mp3"))
        }
    }

    @Test
    fun refusesEveryOtherValue() {
        assertNull(webAddress(null))
        assertEquals(emptyList(), notWebAddresses.filter { webAddress(it) != null }.map { it.take(60) })
        withPlainHttpFixture {
            assertNull(webAddress(null))
            assertEquals(emptyList(), notWebAddresses.filter { webAddress(it) != null }.map { it.take(60) })
        }
    }

    @Test
    fun recognizesPlainHttpFixtureAddresses() {
        listOf(
            "http://127.0.0.1:18764/api/",
            "http://127.0.0.1:18764/media/7.mp3",
            "http://127.0.0.1/api/",
            "HTTP://127.0.0.1:18764/api/",
        ).forEach { assertTrue(isPlainHttpFixtureAddress(it), it) }

        listOf(
            null,
            "",
            "https://app.islamsenegal.com/api/",
            "https://127.0.0.1:18764/api/",
            "http://localhost:18764/api/",
            "http://127.0.0.1@cdn.example/api/",
            "http://127.0.0.1:18764/api/\n",
        ).forEach { assertFalse(isPlainHttpFixtureAddress(it), it.toString()) }
    }

    @Test
    fun decodesAnotherKindOfAddressAsMissingAndWritesAddressesBackUnchanged() {
        val playlist = PlaylistSummary(1, "t", "https://cdn.example/cover.jpg", 0)

        assertEquals(playlist, Json.decodeFromString(Json.encodeToString(playlist)))
        assertNull(Json.decodeFromString<Playlist>("""{"cover_url":null}""").coverUrl)
        assertNull(Json.decodeFromString<Playlist>("{}").coverUrl)
    }
}

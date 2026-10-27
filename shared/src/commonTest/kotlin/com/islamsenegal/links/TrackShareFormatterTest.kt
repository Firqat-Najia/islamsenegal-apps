package com.islamsenegal.links

import com.islamsenegal.player.PlayerTrack
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TrackShareFormatterTest {
    private val track = PlayerTrack(42, "Lecture", "", "https://cdn/audio.mp3", null)

    @Test
    fun sharesExistingWebPageWithoutFollowingRedirect() =
        runTest {
            val client =
                HttpClient(
                    MockEngine { request ->
                        assertEquals("https://islamsenegal.com/a/42", request.url.toString())
                        assertEquals(HttpMethod.Head, request.method)
                        assertEquals("IslamSenegal-LinkCheck", request.headers[HttpHeaders.UserAgent])
                        respond("", HttpStatusCode.Found, headersOf(HttpHeaders.Location, "https://islamsenegal.com/track/99/lecture"))
                    },
                )
            try {
                assertEquals("Lecture\nhttps://islamsenegal.com/a/42", TrackShareFormatter(client).format(track))
            } finally {
                client.close()
            }
        }

    @Test
    fun fallsBackWhenWebPageMissingOrUnavailable() =
        runTest {
            for (status in listOf(HttpStatusCode.NotFound, HttpStatusCode.ServiceUnavailable, HttpStatusCode.OK)) {
                val client = HttpClient(MockEngine { respond("", status) })
                try {
                    assertEquals("Lecture\nhttps://cdn/audio.mp3", TrackShareFormatter(client).format(track))
                } finally {
                    client.close()
                }
            }
            val client = HttpClient(MockEngine { throw IllegalStateException("offline") })
            try {
                assertEquals("Lecture\nhttps://cdn/audio.mp3", TrackShareFormatter(client).format(track))
            } finally {
                client.close()
            }
        }

    @Test
    fun doesNotCheckWebForMissingBackendId() =
        runTest {
            val client = HttpClient(MockEngine { error("No request expected") })
            try {
                assertEquals("Lecture\nhttps://cdn/audio.mp3", TrackShareFormatter(client).format(track.copy(id = 0)))
            } finally {
                client.close()
            }
        }

    @Test
    fun propagatesCancellationInsteadOfSharingAfterScreenCloses() =
        runTest {
            val client = HttpClient(MockEngine { throw CancellationException("closed") })
            try {
                assertFailsWith<CancellationException> { TrackShareFormatter(client).format(track) }
            } finally {
                client.close()
            }
        }
}

package com.islamsenegal.links

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class WebTrackResolverTest {
    @Test
    fun resolvesWebIdToDifferentBackendId() =
        runTest {
            val client =
                HttpClient(
                    MockEngine { request ->
                        assertEquals("https://islamsenegal.com/api/v1/app-links/tracks/7", request.url.toString())
                        respond("""{"launchUrl":"https://islamsenegal.com/a/4242","action":null}""")
                    },
                )
            try {
                assertEquals(4242, WebTrackResolver(client).resolve(7))
            } finally {
                client.close()
            }
        }

    @Test
    fun unavailableIsDifferentFromNetworkOrInvalidResponse() =
        runTest {
            for ((body, status) in listOf(
                """{"launchUrl":null}""" to HttpStatusCode.OK,
                """{"error":"track_not_available"}""" to HttpStatusCode.NotFound,
            )) {
                val client = HttpClient(MockEngine { respond(body, status, headersOf(HttpHeaders.ContentType, "application/json")) })
                try {
                    assertNull(WebTrackResolver(client).resolve(7))
                } finally {
                    client.close()
                }
            }
            for ((body, status) in listOf(
                "" to HttpStatusCode.ServiceUnavailable,
                "{}" to HttpStatusCode.OK,
                "not-json" to HttpStatusCode.OK,
                """{"launchUrl":"https://islamsenegal.com/track/7/title"}""" to HttpStatusCode.OK,
                """{"launchUrl":"https://evil.com/a/4242"}""" to HttpStatusCode.OK,
            )) {
                val client = HttpClient(MockEngine { respond(body, status) })
                try {
                    assertFailsWith<Exception> { WebTrackResolver(client).resolve(7) }
                } finally {
                    client.close()
                }
            }
        }

    @Test
    fun unmarkedOrHtmlNotFoundIsRetryableRatherThanWebOnly() =
        runTest {
            for ((body, contentType) in listOf(
                "" to "application/json",
                """{"message":"Not found"}""" to "application/json",
                """{"error":"unknown"}""" to "application/json",
                "<html>Not found</html>" to "text/html",
                """{"error":"track_not_available"}""" to "text/html",
            )) {
                val client =
                    HttpClient(MockEngine { respond(body, HttpStatusCode.NotFound, headersOf(HttpHeaders.ContentType, contentType)) })
                try {
                    assertFailsWith<Exception> { WebTrackResolver(client).resolve(7) }
                } finally {
                    client.close()
                }
            }
        }

    @Test
    fun networkFailureAndCancellationPropagateForRetryAndArbitration() =
        runTest {
            val offline = HttpClient(MockEngine { error("offline") })
            try {
                assertFailsWith<IllegalStateException> { WebTrackResolver(offline).resolve(7) }
            } finally {
                offline.close()
            }
            val cancelled = HttpClient(MockEngine { throw CancellationException("new link") })
            try {
                assertFailsWith<CancellationException> { WebTrackResolver(cancelled).resolve(7) }
            } finally {
                cancelled.close()
            }
        }
}

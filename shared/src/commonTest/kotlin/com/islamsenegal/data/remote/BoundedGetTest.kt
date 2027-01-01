package com.islamsenegal.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BoundedGetTest {
    private val url = "https://cdn.example/cover.jpg"

    // The time limit runs on a real clock here: the test scheduler would skip it before the engine answers.
    private suspend fun get(
        maxBytes: Int,
        timeoutMs: Long = 10_000,
        answer: suspend MockRequestHandleScope.() -> HttpResponseData,
    ): ByteArray? =
        HttpClient(MockEngine { answer() }).use { client ->
            withContext(Dispatchers.Default) { client.getAtMost(url, maxBytes, timeoutMs) }
        }

    @Test
    fun returnsABodyUpToTheLimit() =
        runTest {
            assertContentEquals(ByteArray(100) { 1 }, get(100) { respond(ByteArray(100) { 1 }) })
            assertEquals(0, get(100) { respond(ByteArray(0)) }?.size)
        }

    @Test
    fun refusesALargerBodyWhetherOrNotItsLengthIsAnnounced() =
        runTest {
            assertNull(get(100) { respond(ByteArray(101), headers = headersOf(HttpHeaders.ContentLength, "101")) })
            assertNull(get(100) { respond(ByteReadChannel(ByteArray(101))) })
        }

    @Test
    fun refusesAnErrorAnswerAndGivesUpAfterTheTimeLimit() =
        runTest {
            assertNull(get(100) { respond(ByteArray(10), HttpStatusCode.NotFound) })
            assertNull(get(100, timeoutMs = 50) { awaitCancellation() })
        }
}

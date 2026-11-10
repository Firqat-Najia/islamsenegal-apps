package com.islamsenegal.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IslamSenegalApiTest {
    private val tracksJson =
        """
        [
          {"id": 1, "title": "First", "audio_url": "https://cdn/1.mp3", "author": {"id": 7, "fullname": "Imam"}},
          {"id": 2, "title": "Second", "unknown_field": true}
        ]
        """.trimIndent()

    private fun apiRespondingWith(
        body: String,
        headers: Headers,
        status: HttpStatusCode = HttpStatusCode.OK,
        onRequest: (Url) -> Unit = {},
    ): IslamSenegalApi {
        val engine =
            MockEngine { request ->
                onRequest(request.url)
                respond(body, status = status, headers = headers)
            }
        val client =
            HttpClient(engine) {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
            }
        return IslamSenegalApi(client)
    }

    private fun jsonHeaders(vararg extra: Pair<String, String>): Headers =
        Headers.build {
            append(HttpHeaders.ContentType, "application/json")
            extra.forEach { (name, value) -> append(name, value) }
        }

    @Test
    fun paginatedResponseReadsTotalPagesHeader() =
        runTest {
            val api = apiRespondingWith(tracksJson, jsonHeaders("X-IS-TotalPages" to "3"))

            val response = api.fetchLatestTracks(page = 2)

            assertEquals(listOf(1, 2), response.items.map { it.id })
            assertEquals(
                "Imam",
                response.items
                    .first()
                    .author
                    ?.fullname,
            )
            assertEquals(3, response.totalPages)
            assertEquals(2, response.currentPage)
            assertTrue(response.hasNextPage)
        }

    @Test
    fun paginatedResponseDefaultsToSinglePageWithoutHeader() =
        runTest {
            val api = apiRespondingWith(tracksJson, jsonHeaders())

            val response = api.fetchLatestTracks(page = 1)

            assertEquals(1, response.totalPages)
            assertFalse(response.hasNextPage)
        }

    @Test
    fun searchSendsTermAndPageParameters() =
        runTest {
            var requested: Url? = null
            val api = apiRespondingWith("[]", jsonHeaders(), onRequest = { requested = it })

            api.searchTracks(query = "tafsir", page = 4)

            val url = requested!!
            assertEquals("/api/track/search", url.encodedPath)
            assertEquals("tafsir", url.parameters["term"])
            assertEquals("4", url.parameters["page"])
        }

    @Test
    fun refreshEndpointsRejectServerErrorsBeforeDecodingTheBody() =
        runTest {
            val error = HttpStatusCode.InternalServerError
            val reciterApi = apiRespondingWith("""{"error":"unavailable"}""", jsonHeaders(), status = error)
            val listApi = apiRespondingWith("[]", jsonHeaders(), status = error)

            assertFailsWith<ServerResponseException> { reciterApi.fetchPlaylistTracks(1, 1) }
            assertFailsWith<ServerResponseException> { listApi.fetchQuranReciters(1) }
            assertFailsWith<ServerResponseException> { listApi.fetchFatawaCategories() }
            assertFailsWith<ServerResponseException> { listApi.fetchFatawaDetails(0, 1) }
        }
}

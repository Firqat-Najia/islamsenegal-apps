package com.islamsenegal.links

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class WebTrackResolver(
    client: HttpClient,
) {
    private val webClient =
        client.config {
            followRedirects = false
            expectSuccess = false
            install(HttpTimeout)
        }
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class Mapping(
        val launchUrl: String?,
    )

    @Serializable
    private data class Unavailable(
        val error: String,
    )

    suspend fun resolve(webId: Long): Int? {
        require(webId > 0)
        val response =
            webClient.get("https://islamsenegal.com/api/v1/app-links/tracks/$webId") {
                timeout { requestTimeoutMillis = 10_000 }
            }
        if (response.status == HttpStatusCode.NotFound) {
            check(response.contentType()?.match(ContentType.Application.Json) == true)
            check(json.decodeFromString<Unavailable>(response.bodyAsText()).error == "track_not_available")
            return null
        }
        check(response.status == HttpStatusCode.OK)
        val launch = json.decodeFromString<Mapping>(response.bodyAsText()).launchUrl ?: return null
        return requireNotNull(TrackLinks.parse(launch))
    }
}

package com.islamsenegal.links

import com.islamsenegal.player.PlayerTrack
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException

class TrackShareFormatter(
    client: HttpClient,
) {
    private val webClient =
        client.config {
            followRedirects = false
            install(HttpTimeout)
        }

    suspend fun format(track: PlayerTrack): String {
        val url = TrackLinks.url(track.id) ?: return TrackLinks.formatShare(track, false)
        val available =
            try {
                webClient
                    .head(url) {
                        header(HttpHeaders.UserAgent, "IslamSenegal-LinkCheck")
                        timeout { requestTimeoutMillis = 5_000 }
                    }.status == HttpStatusCode.Found
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
        return TrackLinks.formatShare(track, available)
    }
}

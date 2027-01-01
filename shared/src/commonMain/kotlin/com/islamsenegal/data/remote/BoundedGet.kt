package com.islamsenegal.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readBuffer
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.readByteArray

/** The body of [url], or null when the answer is not a success, is larger than [maxBytes] or takes longer than [timeoutMs]. */
suspend fun HttpClient.getAtMost(
    url: String,
    maxBytes: Int,
    timeoutMs: Long,
): ByteArray? =
    withTimeoutOrNull(timeoutMs) {
        prepareGet(url).execute { response ->
            if (!response.status.isSuccess() || (response.contentLength() ?: 0L) > maxBytes) return@execute null
            // One byte more than allowed tells a larger body apart without reading the rest of it.
            response
                .bodyAsChannel()
                .readBuffer(maxBytes + 1L)
                .readByteArray()
                .takeIf { it.size <= maxBytes }
        }
    }

package com.islamsenegal.history

import com.islamsenegal.player.PlayerTrack
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.io.IOException

enum class HistoryReplayError {
    NEEDS_CONNECTION,
    UNAVAILABLE,
    TEMPORARY,
}

class HistoryReplay(
    private val getDownload: suspend (Int) -> PlayerTrack?,
    private val fileExists: (String) -> Boolean,
    private val fetchTrack: suspend (Int) -> PlayerTrack,
    private val loadTrack: (PlayerTrack) -> Unit,
) {
    suspend fun play(trackId: Int): HistoryReplayError? {
        val track =
            try {
                getDownload(trackId)?.takeIf { it.localFilePath?.let(fileExists) == true } ?: fetchTrack(trackId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: ResponseException) {
                return when (error.response.status) {
                    HttpStatusCode.NotFound -> HistoryReplayError.UNAVAILABLE
                    else -> HistoryReplayError.TEMPORARY
                }
            } catch (_: IOException) {
                return HistoryReplayError.NEEDS_CONNECTION
            } catch (_: ConnectTimeoutException) {
                return HistoryReplayError.NEEDS_CONNECTION
            } catch (_: SocketTimeoutException) {
                return HistoryReplayError.NEEDS_CONNECTION
            } catch (_: Exception) {
                return HistoryReplayError.TEMPORARY
            }
        currentCoroutineContext().ensureActive()
        return try {
            loadTrack(track)
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            HistoryReplayError.TEMPORARY
        }
    }
}

package com.islamsenegal.data.download

import com.islamsenegal.platform.FileStorage
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class DownloadProgress(
    val trackId: Int,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val progress: Float,
)

sealed class DownloadState {
    data object Idle : DownloadState()

    data class Downloading(
        val progress: Float,
    ) : DownloadState()

    data object Completed : DownloadState()

    data class Failed(
        val error: String,
    ) : DownloadState()
}

class AudioDownloadManager(
    private val httpClient: HttpClient,
    private val fileStorage: FileStorage,
) {
    fun downloadTrack(
        trackId: Int,
        audioUrl: String,
        fileName: String,
    ): Flow<DownloadProgress> =
        flow {
            val dir = fileStorage.getDownloadsDirectory()
            val filePath = "$dir/$fileName"

            httpClient.prepareGet(audioUrl).execute { response ->
                val contentLength = response.headers["Content-Length"]?.toLongOrNull() ?: -1L
                val channel = response.bodyAsChannel()

                val outputFile = kotlinx.io.files.Path(filePath)
                val sink =
                    kotlinx.io.files.SystemFileSystem
                        .sink(outputFile)
                val buffer = kotlinx.io.Buffer()

                var totalBytesRead = 0L
                val readBuffer = ByteArray(8192)

                while (!channel.isClosedForRead) {
                    val bytesRead = channel.readAvailable(readBuffer)
                    if (bytesRead <= 0) break

                    buffer.write(readBuffer, 0, bytesRead)
                    sink.write(buffer, buffer.size)

                    totalBytesRead += bytesRead
                    val progress =
                        if (contentLength > 0) {
                            totalBytesRead.toFloat() / contentLength.toFloat()
                        } else {
                            0f
                        }

                    emit(DownloadProgress(trackId, totalBytesRead, contentLength, progress))
                }

                sink.flush()
                sink.close()
            }
        }
}

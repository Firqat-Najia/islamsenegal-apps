package com.islamsenegal.data.repository

import com.islamsenegal.data.download.AudioDownloadManager
import com.islamsenegal.data.download.DownloadState
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.webAddress
import com.islamsenegal.db.DownloadedTrack
import com.islamsenegal.db.IslamSenegalDatabase
import com.islamsenegal.platform.FileStorage
import com.islamsenegal.player.AudioQualitySettings
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.plainDescription
import com.islamsenegal.player.selectAudioSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

class DownloadRepository(
    private val database: IslamSenegalDatabase,
    private val downloadManager: AudioDownloadManager,
    private val fileStorage: FileStorage,
    private val qualitySettings: AudioQualitySettings,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queries get() = database.islamSenegalQueries

    private val _activeDownloads = MutableStateFlow<Map<Int, DownloadState>>(emptyMap())
    val activeDownloads: StateFlow<Map<Int, DownloadState>> = _activeDownloads.asStateFlow()

    private val _downloadedIds = MutableStateFlow<Set<Int>>(emptySet())
    val downloadedIds: StateFlow<Set<Int>> = _downloadedIds.asStateFlow()

    init {
        refreshDownloadedIds()
    }

    private fun refreshDownloadedIds() {
        _downloadedIds.value =
            queries
                .selectAllDownloads()
                .executeAsList()
                .map { it.id.toInt() }
                .toSet()
    }

    fun getDownloadState(trackId: Int): DownloadState {
        val active = _activeDownloads.value[trackId]
        if (active != null) return active
        return if (trackId in _downloadedIds.value) DownloadState.Completed else DownloadState.Idle
    }

    fun getAllDownloads(): Flow<List<com.islamsenegal.db.DownloadedTrack>> =
        flow {
            emit(queries.selectAllDownloads().executeAsList())
        }.flowOn(Dispatchers.IO)

    fun isDownloaded(id: Int): Boolean = queries.isDownloaded(id.toLong()).executeAsOne()

    fun getLocalFilePath(id: Int): String? {
        if (id !in downloadedIds.value) return null

        return queries.getLocalFilePath(id.toLong()).executeAsOneOrNull()?.takeIf(fileStorage::fileExists)
    }

    fun getDownloadedTrack(id: Int): PlayerTrack? = queries.selectDownloadById(id.toLong()).executeAsOneOrNull()?.toPlayerTrack()

    fun downloadTrack(track: AudioTrack) {
        val trackId = track.id ?: return
        val audioUrl = selectAudioSource(track.audioUrl, track.sdAudioUrl, qualitySettings.quality.value).url.ifEmpty { return }
        val fileName = "track_$trackId.mp3"

        _activeDownloads.value = _activeDownloads.value + (trackId to DownloadState.Downloading(0f))

        scope.launch {
            try {
                downloadManager.downloadTrack(trackId, audioUrl, fileName).collect { progress ->
                    _activeDownloads.value = _activeDownloads.value +
                        (trackId to DownloadState.Downloading(progress.progress))
                }

                val localPath = "${fileStorage.getDownloadsDirectory()}/$fileName"
                val fileSize = fileStorage.getFileSize(localPath)

                queries.insertDownload(
                    id = trackId.toLong(),
                    title = track.title,
                    description = track.description,
                    imageUrl = track.imageUrl,
                    audioUrl = track.audioUrl,
                    localFilePath = localPath,
                    duration = track.duration?.toLong(),
                    authorName = track.authorDisplayName,
                    authorPhoto = track.author?.photo,
                    categoryName = track.category?.name,
                    fileSizeBytes = fileSize,
                )

                refreshDownloadedIds()
                _activeDownloads.value = _activeDownloads.value + (trackId to DownloadState.Completed)
            } catch (e: Exception) {
                _activeDownloads.value = _activeDownloads.value +
                    (trackId to DownloadState.Failed(e.message ?: "Download failed"))
            }
        }
    }

    fun deleteDownload(id: Int) {
        scope.launch {
            val localPath = queries.getLocalFilePath(id.toLong()).executeAsOneOrNull()
            localPath?.let { fileStorage.deleteFile(it) }
            queries.deleteDownloadById(id.toLong())
            _activeDownloads.value = _activeDownloads.value - id
            refreshDownloadedIds()
        }
    }
}

/** A saved download: it plays from its file, and its stored addresses are checked like those of the API. */
internal fun DownloadedTrack.toPlayerTrack(): PlayerTrack =
    PlayerTrack(
        id = id.toInt(),
        title = title.orEmpty(),
        artist = authorName.orEmpty(),
        audioUrl = webAddress(audioUrl).orEmpty(),
        artworkUrl = webAddress(imageUrl) ?: webAddress(authorPhoto),
        durationMs = duration ?: 0L,
        description = plainDescription(description),
        localFilePath = localFilePath,
    )

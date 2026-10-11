package com.islamsenegal.ui.screens.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Author
import com.islamsenegal.data.models.Category
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.db.DownloadedTrack
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DownloadsViewModel(
    private val downloadRepository: DownloadRepository,
    private val playerController: AudioPlayerController,
) : ViewModel() {
    val downloads: StateFlow<List<DownloadedAudioTrack>> =
        downloadRepository
            .getAllDownloads()
            .map { list -> list.map { it.toDownloadedAudioTrack() } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onTrackClicked(
        track: DownloadedAudioTrack,
        allTracks: List<DownloadedAudioTrack>,
        index: Int,
    ) {
        val playerTracks =
            allTracks.map {
                it.audioTrack.toPlayerTrack(localFilePath = it.localFilePath)
            }
        playerController.loadQueue(playerTracks, startIndex = index)
    }

    fun deleteDownload(id: Int) {
        viewModelScope.launch {
            downloadRepository.deleteDownload(id)
        }
    }
}

data class DownloadedAudioTrack(
    val audioTrack: AudioTrack,
    val localFilePath: String,
    val fileSizeBytes: Long,
)

private fun DownloadedTrack.toDownloadedAudioTrack(): DownloadedAudioTrack =
    DownloadedAudioTrack(
        audioTrack =
            AudioTrack(
                id = id.toInt(),
                title = title,
                description = description,
                imageUrl = imageUrl,
                audioUrl = audioUrl,
                duration = duration?.toInt(),
                author = Author(fullname = authorName, photo = authorPhoto),
                category = Category(name = categoryName),
            ),
        localFilePath = localFilePath,
        fileSizeBytes = fileSizeBytes,
    )

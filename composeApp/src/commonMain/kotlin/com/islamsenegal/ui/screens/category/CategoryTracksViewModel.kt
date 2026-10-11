package com.islamsenegal.ui.screens.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.repository.CategoryRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.flow.Flow

class CategoryTracksViewModel(
    private val categoryId: Int,
    private val repository: CategoryRepository,
    private val playerController: AudioPlayerController,
) : ViewModel() {
    val tracks: Flow<PagingData<AudioTrack>> =
        repository.getTracksByCategory(categoryId).cachedIn(viewModelScope)

    fun onTrackClicked(track: AudioTrack) {
        playerController.loadTrack(track.toPlayerTrack())
    }
}

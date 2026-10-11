package com.islamsenegal.ui.screens.postdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PostDetailUiState(
    val track: AudioTrack? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

class PostDetailViewModel(
    private val trackId: Int,
    private val favoriteRepository: FavoriteRepository,
    private val playerController: AudioPlayerController,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PostDetailUiState())
    val uiState: StateFlow<PostDetailUiState> = _uiState.asStateFlow()

    val isFavorite: StateFlow<Boolean> =
        favoriteRepository
            .isFavorite(trackId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setTrack(track: AudioTrack) {
        _uiState.value = _uiState.value.copy(track = track)
    }

    fun playTrack() {
        val track = _uiState.value.track ?: return
        playerController.loadTrack(track.toPlayerTrack())
    }

    fun toggleFavorite() {
        val track = _uiState.value.track ?: return
        viewModelScope.launch {
            if (isFavorite.value) {
                track.id?.let { favoriteRepository.removeFavorite(it) }
            } else {
                favoriteRepository.addFavorite(track)
            }
        }
    }
}

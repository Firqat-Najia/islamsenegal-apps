package com.islamsenegal.ui.screens.fatawa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamsenegal.data.models.Playlist
import com.islamsenegal.data.repository.PlaylistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FatawaListUiState(
    val categories: List<Playlist> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

class FatawaListViewModel(
    private val playlistRepository: PlaylistRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FatawaListUiState())
    val uiState: StateFlow<FatawaListUiState> = _uiState.asStateFlow()

    init {
        loadCategories()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val categories = playlistRepository.getFatawaCategories()
                _uiState.value =
                    _uiState.value.copy(
                        categories = categories,
                        isLoading = false,
                    )
            } catch (e: Exception) {
                _uiState.value =
                    _uiState.value.copy(
                        isLoading = false,
                        error = e.message,
                    )
            }
        }
    }
}

package com.islamsenegal.ui.screens.fatawa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamsenegal.data.models.Playlist
import com.islamsenegal.data.repository.PlaylistRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FatawaListUiState(
    val categories: List<Playlist>? = null,
    val isLoading: Boolean = false,
    val error: Throwable? = null,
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
        if (_uiState.value.isLoading) return
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val categories = playlistRepository.getFatawaCategories()
                _uiState.value =
                    _uiState.value.copy(
                        categories = categories,
                        isLoading = false,
                    )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value =
                    _uiState.value.copy(
                        isLoading = false,
                        error = e,
                    )
            }
        }
    }
}

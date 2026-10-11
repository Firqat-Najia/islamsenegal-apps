package com.islamsenegal.ui.screens.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.islamsenegal.data.models.Playlist
import com.islamsenegal.data.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow

class QuranListViewModel(
    playlistRepository: PlaylistRepository,
) : ViewModel() {
    val quranReciters: Flow<PagingData<Playlist>> =
        playlistRepository
            .getQuranReciters()
            .cachedIn(viewModelScope)
}

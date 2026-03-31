package com.islamsenegal.ui.screens.author

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.islamsenegal.data.models.Author
import com.islamsenegal.data.repository.AuthorRepository
import kotlinx.coroutines.flow.Flow

class AuthorListViewModel(
    private val repository: AuthorRepository
) : ViewModel() {

    val authors: Flow<PagingData<Author>> = repository.getAuthors().cachedIn(viewModelScope)
}

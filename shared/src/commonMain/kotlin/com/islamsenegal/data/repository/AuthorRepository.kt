package com.islamsenegal.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Author
import com.islamsenegal.data.paging.AuthorPagingSource
import com.islamsenegal.data.paging.AuthorTracksPagingSource
import com.islamsenegal.data.remote.IslamSenegalApi
import kotlinx.coroutines.flow.Flow

class AuthorRepository(
    private val api: IslamSenegalApi,
) {
    companion object {
        private const val PAGE_SIZE = 20
    }

    fun getAuthors(): Flow<PagingData<Author>> =
        Pager(
            config =
                PagingConfig(
                    pageSize = PAGE_SIZE,
                    prefetchDistance = PAGE_SIZE / 2,
                    enablePlaceholders = false,
                ),
            pagingSourceFactory = { AuthorPagingSource(api) },
        ).flow

    fun getTracksByAuthor(authorId: Int): Flow<PagingData<AudioTrack>> =
        Pager(
            config =
                PagingConfig(
                    pageSize = PAGE_SIZE,
                    prefetchDistance = PAGE_SIZE / 2,
                    enablePlaceholders = false,
                ),
            pagingSourceFactory = { AuthorTracksPagingSource(api, authorId) },
        ).flow
}

package com.islamsenegal.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Category
import com.islamsenegal.data.paging.CategoryTracksPagingSource
import com.islamsenegal.data.remote.IslamSenegalApi
import kotlinx.coroutines.flow.Flow

class CategoryRepository(
    private val api: IslamSenegalApi,
) {
    companion object {
        private const val PAGE_SIZE = 20
    }

    suspend fun getCategories(): List<Category> = api.fetchCategories()

    fun getTracksByCategory(categoryId: Int): Flow<PagingData<AudioTrack>> =
        Pager(
            config =
                PagingConfig(
                    pageSize = PAGE_SIZE,
                    prefetchDistance = PAGE_SIZE / 2,
                    enablePlaceholders = false,
                ),
            pagingSourceFactory = { CategoryTracksPagingSource(api, categoryId) },
        ).flow
}

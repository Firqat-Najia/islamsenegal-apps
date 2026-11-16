package com.islamsenegal.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.islamsenegal.data.models.WrittenFatawaHome
import com.islamsenegal.data.models.WrittenFatwa
import com.islamsenegal.data.models.WrittenFatwaSummary
import com.islamsenegal.data.models.WrittenFatwaThemeDetail
import com.islamsenegal.data.paging.WrittenFatwaPagingSource
import com.islamsenegal.data.remote.IslamSenegalApi
import kotlinx.coroutines.flow.Flow

class WrittenFatwaRepository(
    private val api: IslamSenegalApi,
) {
    suspend fun getHome(): WrittenFatawaHome = api.fetchWrittenFatawasHome()

    suspend fun getTheme(slug: String): WrittenFatwaThemeDetail = api.fetchWrittenFatwaTheme(slug)

    suspend fun getFatwa(id: Int): WrittenFatwa = api.fetchWrittenFatwa(id)

    fun themeQuestions(slug: String): Flow<PagingData<WrittenFatwaSummary>> =
        pager { WrittenFatwaPagingSource({ api.fetchWrittenFatwaThemeQuestions(slug, it) }) }

    fun search(
        query: String,
        onTotal: (Int) -> Unit,
    ): Flow<PagingData<WrittenFatwaSummary>> = pager { WrittenFatwaPagingSource({ api.searchWrittenFatawas(query, it) }, onTotal) }

    private fun pager(source: () -> WrittenFatwaPagingSource) =
        Pager(
            config = PagingConfig(pageSize = PAGE_SIZE, prefetchDistance = PAGE_SIZE / 2, enablePlaceholders = false),
            pagingSourceFactory = source,
        ).flow

    private companion object {
        const val PAGE_SIZE = 20
    }
}

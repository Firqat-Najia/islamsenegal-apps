package com.islamsenegal.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.islamsenegal.data.local.BrowsingCache
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.paging.FatawaDetailsPagingSource
import com.islamsenegal.data.paging.SearchPagingSource
import com.islamsenegal.data.paging.TrackPagingSource
import com.islamsenegal.data.remote.IslamSenegalApi
import kotlinx.coroutines.flow.Flow

class TrackRepository(
    private val api: IslamSenegalApi,
    private val cache: BrowsingCache? = null,
) {
    companion object {
        private const val PAGE_SIZE = 20
    }

    fun getLatestTracks(): Flow<PagingData<AudioTrack>> =
        Pager(
            config =
                PagingConfig(
                    pageSize = PAGE_SIZE,
                    prefetchDistance = PAGE_SIZE / 2,
                    enablePlaceholders = false,
                ),
            pagingSourceFactory = { TrackPagingSource(api, cache) },
        ).flow

    suspend fun savedLatestTracks(): List<AudioTrack> = cache?.latestTracks().orEmpty()

    fun searchTracks(
        query: String,
        onTotal: (Int) -> Unit = {},
    ): Flow<PagingData<AudioTrack>> =
        Pager(
            config =
                PagingConfig(
                    pageSize = PAGE_SIZE,
                    prefetchDistance = PAGE_SIZE / 2,
                    enablePlaceholders = false,
                ),
            pagingSourceFactory = { SearchPagingSource(api, query, onTotal) },
        ).flow

    suspend fun getTrack(id: Int): AudioTrack = api.fetchTrack(id)

    fun getFatawaDetails(tagId: Int): Flow<PagingData<AudioTrack>> =
        Pager(
            config =
                PagingConfig(
                    pageSize = PAGE_SIZE,
                    prefetchDistance = PAGE_SIZE / 2,
                    enablePlaceholders = false,
                ),
            pagingSourceFactory = { FatawaDetailsPagingSource(api, tagId) },
        ).flow
}

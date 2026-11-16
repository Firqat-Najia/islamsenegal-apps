package com.islamsenegal.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.remote.IslamSenegalApi

class SearchPagingSource(
    private val api: IslamSenegalApi,
    private val query: String,
    private val onTotal: (Int) -> Unit = {},
) : PagingSource<Int, AudioTrack>() {
    override fun getRefreshKey(state: PagingState<Int, AudioTrack>): Int? =
        state.anchorPosition?.let { position ->
            state.closestPageToPosition(position)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(position)?.nextKey?.minus(1)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, AudioTrack> {
        val page = params.key ?: 1
        return try {
            val response = api.searchTracks(query, page)
            onTotal(response.totalItems)
            LoadResult.Page(
                data = response.items,
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (response.hasNextPage) page + 1 else null,
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}

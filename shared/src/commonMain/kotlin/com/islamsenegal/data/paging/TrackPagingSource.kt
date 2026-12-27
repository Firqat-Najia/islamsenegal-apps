package com.islamsenegal.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.islamsenegal.data.local.BrowsingCache
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.remote.IslamSenegalApi
import kotlinx.coroutines.CancellationException

class TrackPagingSource(
    private val api: IslamSenegalApi,
    private val cache: BrowsingCache?,
) : PagingSource<Int, AudioTrack>() {
    override fun getRefreshKey(state: PagingState<Int, AudioTrack>): Int? =
        state.anchorPosition?.let { position ->
            state.closestPageToPosition(position)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(position)?.nextKey?.minus(1)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, AudioTrack> {
        val page = params.key ?: 1
        return try {
            val response = api.fetchLatestTracks(page)
            if (page == 1) cache?.saveLatestTracks(response.items)
            LoadResult.Page(
                data = response.items,
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (response.hasNextPage) page + 1 else null,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}

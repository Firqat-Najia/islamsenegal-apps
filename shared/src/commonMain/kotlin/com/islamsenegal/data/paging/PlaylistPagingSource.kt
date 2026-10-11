package com.islamsenegal.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.islamsenegal.data.models.Playlist
import com.islamsenegal.data.remote.IslamSenegalApi

class PlaylistPagingSource(
    private val api: IslamSenegalApi,
    private val isQuran: Boolean = false,
) : PagingSource<Int, Playlist>() {
    override fun getRefreshKey(state: PagingState<Int, Playlist>): Int? =
        state.anchorPosition?.let { position ->
            state.closestPageToPosition(position)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(position)?.nextKey?.minus(1)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Playlist> {
        val page = params.key ?: 1
        return try {
            val response =
                if (isQuran) {
                    api.fetchQuranReciters(page)
                } else {
                    api.fetchPlaylists(page)
                }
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

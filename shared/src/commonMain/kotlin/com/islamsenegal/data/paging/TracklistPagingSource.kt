package com.islamsenegal.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.islamsenegal.data.models.Track
import com.islamsenegal.data.remote.IslamSenegalApi

class TracklistPagingSource(
    private val api: IslamSenegalApi,
    private val playlistId: Int
) : PagingSource<Int, Track>() {

    override fun getRefreshKey(state: PagingState<Int, Track>): Int? {
        return state.anchorPosition?.let { position ->
            state.closestPageToPosition(position)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(position)?.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Track> {
        val page = params.key ?: 1
        return try {
            val playlistTracks = api.fetchPlaylistTracks(playlistId, page)
            LoadResult.Page(
                data = playlistTracks.tracks,
                prevKey = if (page == 1) null else page - 1,
                nextKey = null // Playlist tracks are loaded all at once
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}

package com.islamsenegal.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.islamsenegal.data.models.PlayablePlaylist
import com.islamsenegal.data.models.Playlist
import com.islamsenegal.data.models.PlaylistSummary
import com.islamsenegal.data.models.Track
import com.islamsenegal.data.paging.PlaylistLibraryPagingSource
import com.islamsenegal.data.paging.PlaylistPagingSource
import com.islamsenegal.data.paging.TracklistPagingSource
import com.islamsenegal.data.remote.IslamSenegalApi
import kotlinx.coroutines.flow.Flow

class PlaylistRepository(
    private val api: IslamSenegalApi,
) {
    companion object {
        private const val PAGE_SIZE = 20
    }

    fun getPlaylistLibrary(title: String): Flow<PagingData<PlaylistSummary>> =
        Pager(
            config = PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false),
            pagingSourceFactory = { PlaylistLibraryPagingSource { page -> api.fetchPlaylistLibrary(page, title) } },
        ).flow

    suspend fun getPlayablePlaylist(id: Int): PlayablePlaylist = api.fetchPlayablePlaylist(id)

    fun getQuranReciters(): Flow<PagingData<Playlist>> =
        Pager(
            config =
                PagingConfig(
                    pageSize = PAGE_SIZE,
                    prefetchDistance = PAGE_SIZE / 2,
                    enablePlaceholders = false,
                ),
            pagingSourceFactory = { PlaylistPagingSource(api, isQuran = true) },
        ).flow

    suspend fun getFatawaCategories(): List<Playlist> = api.fetchFatawaCategories()

    fun getPlaylistTracks(playlistId: Int): Flow<PagingData<Track>> =
        Pager(
            config =
                PagingConfig(
                    pageSize = PAGE_SIZE,
                    prefetchDistance = PAGE_SIZE / 2,
                    enablePlaceholders = false,
                ),
            pagingSourceFactory = { TracklistPagingSource(api, playlistId) },
        ).flow
}

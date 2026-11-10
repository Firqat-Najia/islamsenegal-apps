package com.islamsenegal.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.islamsenegal.data.models.PaginatedResponse
import com.islamsenegal.data.models.PlaylistSummary
import kotlinx.coroutines.CancellationException

internal class PlaylistLibraryPagingSource(
    private val loadPage: suspend (Int) -> PaginatedResponse<PlaylistSummary>,
) : PagingSource<Int, PlaylistSummary>() {
    override fun getRefreshKey(state: PagingState<Int, PlaylistSummary>): Int? =
        state.anchorPosition?.let { position ->
            state.closestPageToPosition(position)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(position)?.nextKey?.minus(1)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, PlaylistSummary> {
        val page = params.key ?: 1
        return try {
            val response = loadPage(page)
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

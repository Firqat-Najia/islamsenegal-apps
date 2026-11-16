package com.islamsenegal.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.islamsenegal.data.models.PaginatedResponse
import com.islamsenegal.data.models.WrittenFatwaSummary
import kotlinx.coroutines.CancellationException

/**
 * One list of written fatwa summaries. A question published while the reader
 * scrolls shifts later pages by one, so a repeated id is dropped rather than
 * shown twice (two equal keys would crash the list).
 */
class WrittenFatwaPagingSource(
    private val fetch: suspend (page: Int) -> PaginatedResponse<WrittenFatwaSummary>,
    private val onTotal: (Int) -> Unit = {},
) : PagingSource<Int, WrittenFatwaSummary>() {
    private val seen = mutableSetOf<Int>()

    override fun getRefreshKey(state: PagingState<Int, WrittenFatwaSummary>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, WrittenFatwaSummary> {
        val page = params.key ?: 1
        return try {
            val response = fetch(page)
            onTotal(response.totalItems)
            LoadResult.Page(
                data = response.items.filter { seen.add(it.id) },
                prevKey = null,
                nextKey = if (response.hasNextPage) page + 1 else null,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}

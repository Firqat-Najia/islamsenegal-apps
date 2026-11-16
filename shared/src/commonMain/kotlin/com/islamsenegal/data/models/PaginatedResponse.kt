package com.islamsenegal.data.models

data class PaginatedResponse<T>(
    val items: List<T>,
    val totalPages: Int,
    val currentPage: Int,
    // From X-IS-Total; endpoints that do not send it report 0.
    val totalItems: Int = 0,
) {
    val hasNextPage: Boolean get() = currentPage < totalPages
}

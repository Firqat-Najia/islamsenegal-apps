package com.islamsenegal.data.models

data class PaginatedResponse<T>(
    val items: List<T>,
    val totalPages: Int,
    val currentPage: Int,
) {
    val hasNextPage: Boolean get() = currentPage < totalPages
}

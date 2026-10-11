package com.islamsenegal.util

sealed class AppResult<out T> {
    data class Success<T>(
        val data: T,
    ) : AppResult<T>()

    data class Error(
        val exception: AppException,
    ) : AppResult<Nothing>()

    data object Loading : AppResult<Nothing>()
}

sealed class AppException(
    override val message: String? = null,
) : Exception(message) {
    data class NetworkException(
        override val message: String? = null,
    ) : AppException(message)

    data class ServerException(
        val code: Int,
        override val message: String? = null,
    ) : AppException(message)

    data class ParseException(
        override val message: String? = null,
    ) : AppException(message)

    data class UnknownException(
        override val message: String? = null,
    ) : AppException(message)
}

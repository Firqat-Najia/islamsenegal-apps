package com.islamsenegal.ui.util

import com.islamsenegal.shared.Res
import com.islamsenegal.shared.error_network
import com.islamsenegal.shared.error_server
import com.islamsenegal.shared.no_data
import com.islamsenegal.util.AppException
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import kotlinx.io.IOException
import org.jetbrains.compose.resources.StringResource

fun errorMessageRes(error: Throwable?): StringResource =
    when (error) {
        is AppException.NetworkException, is IOException, is ConnectTimeoutException, is SocketTimeoutException,
        is HttpRequestTimeoutException,
        -> Res.string.error_network
        is AppException.ServerException, is ResponseException -> Res.string.error_server
        else -> Res.string.no_data
    }

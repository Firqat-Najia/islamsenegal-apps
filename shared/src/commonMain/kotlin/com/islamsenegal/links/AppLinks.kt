package com.islamsenegal.links

import io.ktor.http.URLParserException
import io.ktor.http.Url

sealed interface LinkTarget {
    data object Home : LinkTarget

    data class BackendTrack(
        val id: Int,
    ) : LinkTarget
}

object AppLinks {
    fun parse(value: String): LinkTarget? {
        val url =
            try {
                Url(value)
            } catch (_: URLParserException) {
                return null
            }
        if (url.protocol.name != "https" ||
            url.host != "islamsenegal.com" ||
            url.port != 443 ||
            !url.user.isNullOrEmpty() ||
            !url.password.isNullOrEmpty()
        ) {
            return null
        }
        val path = url.encodedPath
        if (path.isEmpty() || path == "/" || path == "/open/home") return LinkTarget.Home
        if (!Regex("/a/[0-9]+").matches(path)) return null
        return path
            .removePrefix("/a/")
            .toIntOrNull()
            ?.takeIf { it > 0 }
            ?.let(LinkTarget::BackendTrack)
    }

    fun url(target: LinkTarget): String =
        when (target) {
            LinkTarget.Home -> "https://islamsenegal.com/open/home"
            is LinkTarget.BackendTrack -> "https://islamsenegal.com/a/${target.id}"
        }
}

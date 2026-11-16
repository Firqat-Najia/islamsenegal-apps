package com.islamsenegal.links

import io.ktor.http.URLParserException
import io.ktor.http.Url

sealed interface LinkTarget {
    data object Home : LinkTarget

    data class BackendTrack(
        val id: Int,
    ) : LinkTarget

    data class Playlist(
        val id: Int,
    ) : LinkTarget

    data class WrittenFatwa(
        val id: Int,
    ) : LinkTarget

    data class WebTrack(
        val id: Long,
        val url: String,
    ) : LinkTarget
}

object AppLinks {
    fun parse(value: String): LinkTarget? {
        val url = websiteUrl(value) ?: return null
        val path = url.encodedPath
        if (path.isEmpty() || path == "/" || path == "/open/home") return LinkTarget.Home
        val playlist = Regex("/p/([1-9][0-9]*)").matchEntire(path)
        if (playlist != null) {
            return playlist.groupValues[1].toIntOrNull()?.let(LinkTarget::Playlist)
        }
        val writtenFatwa = Regex("/f/([1-9][0-9]*)").matchEntire(path)
        if (writtenFatwa != null) {
            return writtenFatwa.groupValues[1].toIntOrNull()?.let(LinkTarget::WrittenFatwa)
        }
        val web = Regex("/track/([0-9]+)(?:/[^/]+)?").matchEntire(path)
        if (web != null) {
            val id = web.groupValues[1].toLongOrNull()?.takeIf { it > 0 } ?: return null
            return LinkTarget.WebTrack(id, value)
        }
        if (!Regex("/a/[0-9]+").matches(path)) return null
        return path
            .removePrefix("/a/")
            .toIntOrNull()
            ?.takeIf { it > 0 }
            ?.let(LinkTarget::BackendTrack)
    }

    fun isWebsiteUrl(value: String): Boolean = websiteUrl(value) != null

    private fun websiteUrl(value: String): Url? {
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
        return url
    }

    fun url(target: LinkTarget): String =
        when (target) {
            LinkTarget.Home -> "https://islamsenegal.com/open/home"
            is LinkTarget.BackendTrack -> "https://islamsenegal.com/a/${target.id}"
            is LinkTarget.Playlist -> "https://islamsenegal.com/p/${target.id}"
            is LinkTarget.WrittenFatwa -> "https://islamsenegal.com/f/${target.id}"
            is LinkTarget.WebTrack -> target.url
        }
}

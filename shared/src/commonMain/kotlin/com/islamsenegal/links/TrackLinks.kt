package com.islamsenegal.links

import com.islamsenegal.player.PlayerTrack
import io.ktor.http.URLDecodeException
import io.ktor.http.URLParserException
import io.ktor.http.Url
import io.ktor.http.parseQueryString

object TrackLinks {
    fun url(trackId: Int): String? = if (trackId > 0) "https://islamsenegal.com/a/$trackId" else null

    fun parse(value: String): Int? {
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
        if (!Regex("/a/[0-9]+").matches(path)) return null
        return path.removePrefix("/a/").toIntOrNull()?.takeIf { it > 0 }
    }

    fun parseReferrer(value: String): Int? {
        val ids =
            try {
                parseQueryString(value).getAll("track") ?: return null
            } catch (_: URLDecodeException) {
                return null
            }
        return ids
            .singleOrNull()
            ?.takeIf { it.all(Char::isDigit) }
            ?.toIntOrNull()
            ?.takeIf { it > 0 }
    }

    fun formatShare(
        track: PlayerTrack,
        webPageAvailable: Boolean,
    ): String {
        val link = if (webPageAvailable) url(track.id) ?: track.audioUrl else track.audioUrl
        return "${track.title}\n$link"
    }
}

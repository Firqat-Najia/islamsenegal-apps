package com.islamsenegal.links

import com.islamsenegal.player.PlayerTrack
import io.ktor.http.URLDecodeException
import io.ktor.http.parseQueryString

object TrackLinks {
    fun url(trackId: Int): String? = if (trackId > 0) "https://islamsenegal.com/a/$trackId" else null

    fun parse(value: String): Int? = (AppLinks.parse(value) as? LinkTarget.BackendTrack)?.id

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

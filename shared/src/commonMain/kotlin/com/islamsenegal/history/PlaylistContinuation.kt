package com.islamsenegal.history

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.db.ListeningHistory

fun playlistContinuationIndex(
    tracks: List<AudioTrack>,
    history: Map<Long, ListeningHistory>,
): Int? {
    if (history.isEmpty()) return null
    var recent: ListeningHistory? = null
    var recentIndex = 0
    tracks.forEachIndexed { index, track ->
        val entry = track.id?.let { history[it.toLong()] } ?: return@forEachIndexed
        if (entry.listenedAt > (recent?.listenedAt ?: Long.MIN_VALUE)) {
            recent = entry
            recentIndex = index
        }
    }
    val latest = recent ?: return null
    if (latest.positionMs > 0 || latest.completed == 0L) return recentIndex
    return (recentIndex + 1 until tracks.size).firstOrNull { index ->
        val id = tracks[index].id ?: return@firstOrNull false
        val entry = history[id.toLong()]
        entry == null || entry.positionMs > 0L || entry.completed == 0L
    }
}

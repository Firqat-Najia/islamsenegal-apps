package com.islamsenegal.history

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.islamsenegal.data.models.webAddress
import com.islamsenegal.db.IslamSenegalDatabase
import com.islamsenegal.db.ListeningHistory
import com.islamsenegal.player.PlayerTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ListeningHistoryRepository(
    private val database: IslamSenegalDatabase,
) {
    private val queries get() = database.islamSenegalQueries

    /** The history, newest first. A picture address saved by an earlier version is checked like one from the API. */
    fun observe(): Flow<List<ListeningHistory>> =
        queries.selectHistory().asFlow().mapToList(Dispatchers.IO).map { rows ->
            rows.map { it.copy(artworkUrl = webAddress(it.artworkUrl)) }
        }

    fun record(
        track: PlayerTrack,
        listenedAt: Long,
    ) {
        if (track.id == 0) return
        queries.transaction {
            queries.upsertHistory(track.id.toLong(), track.title, track.artist, track.artworkUrl, listenedAt)
            queries.pruneHistory(500)
        }
    }

    fun resumePosition(trackId: Int): Long {
        if (trackId == 0) return 0
        val row = queries.selectHistoryById(trackId.toLong()).executeAsOneOrNull() ?: return 0
        return row.positionMs
    }

    fun savePosition(
        trackId: Int,
        positionMs: Long,
        durationMs: Long,
    ) {
        if (trackId == 0) return
        queries.updateHistoryPosition(resumablePosition(positionMs, durationMs), durationMs, trackId.toLong())
    }

    fun markCompleted(trackId: Int) = queries.markHistoryCompleted(trackId.toLong())

    fun remove(trackId: Int) = queries.removeHistory(trackId.toLong())

    fun clear() = queries.clearHistory()
}

private fun resumablePosition(
    positionMs: Long,
    durationMs: Long,
): Long = if (durationMs >= 120_000 && durationMs - positionMs > 30_000) positionMs.coerceAtLeast(0) else 0

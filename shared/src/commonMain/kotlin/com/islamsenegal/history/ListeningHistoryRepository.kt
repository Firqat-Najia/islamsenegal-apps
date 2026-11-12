package com.islamsenegal.history

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.islamsenegal.db.IslamSenegalDatabase
import com.islamsenegal.db.ListeningHistory
import com.islamsenegal.player.PlayerTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow

class ListeningHistoryRepository(
    private val database: IslamSenegalDatabase,
) {
    private val queries get() = database.islamSenegalQueries

    fun observe(): Flow<List<ListeningHistory>> = queries.selectHistory().asFlow().mapToList(Dispatchers.IO)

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

    fun remove(trackId: Int) = queries.removeHistory(trackId.toLong())

    fun clear() = queries.clearHistory()
}

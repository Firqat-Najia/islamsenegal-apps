package com.islamsenegal.history

import com.islamsenegal.db.ListeningHistory

data class ListeningHistoryProgress(
    val fraction: Float,
    val minutesLeft: Int,
)

val ListeningHistory.isCompleted: Boolean get() = completed != 0L

fun ListeningHistory.resumeProgress(): ListeningHistoryProgress? {
    // The repository saves zero for non-resumable positions; keep its rule as the single source of truth.
    if (positionMs == 0L) return null
    return ListeningHistoryProgress(
        fraction = positionMs.toFloat() / durationMs,
        minutesLeft = ((durationMs - positionMs + 59_999) / 60_000).toInt(),
    )
}

package com.islamsenegal.history

import com.islamsenegal.player.PlaybackObservation
import com.islamsenegal.player.PlayerTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.TimeSource

class ListeningHistoryRecorder(
    private val record: suspend (PlayerTrack, Long) -> Unit,
    private val markCompleted: suspend (Int) -> Unit,
    private val monotonicMs: () -> Long = defaultMonotonicClock(),
    private val epochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    fun start(
        events: Flow<PlaybackObservation>,
        scope: CoroutineScope,
    ) = scope.launch {
        var previous: PlaybackObservation? = null
        var previousTime = 0L
        var playedMs = 0L
        var recorded = false
        var markedCompleted = false
        var playedSinceSeek = false
        var seekOccurred = false
        events.collect { sample ->
            val now = monotonicMs()
            val last = previous
            if (last?.occurrence != sample.occurrence) {
                playedMs = 0
                recorded = false
                markedCompleted = false
                playedSinceSeek = false
                seekOccurred = false
            } else if (sample.discontinuity) {
                playedSinceSeek = false
                seekOccurred = true
            } else if (last.playing) {
                val advancedMs = ((sample.positionMs - last.positionMs).coerceAtLeast(0) / last.speed).toLong()
                val elapsedMs = (now - previousTime).coerceAtLeast(0)
                playedMs += minOf(advancedMs, elapsedMs)
                if (advancedMs > 0) playedSinceSeek = true
            }
            val finishedThroughPlayback = sample.completed && playedSinceSeek && !seekOccurred
            if (!recorded && (playedMs >= 10_000 || finishedThroughPlayback)) {
                recorded = true
                record(sample.track, epochMs())
            }
            if (sample.completed && recorded && playedSinceSeek && !markedCompleted) {
                markedCompleted = true
                markCompleted(sample.track.id)
            }
            previous = sample
            previousTime = now
        }
    }
}

private fun defaultMonotonicClock(): () -> Long {
    val origin = TimeSource.Monotonic.markNow()
    return { origin.elapsedNow().inWholeMilliseconds }
}

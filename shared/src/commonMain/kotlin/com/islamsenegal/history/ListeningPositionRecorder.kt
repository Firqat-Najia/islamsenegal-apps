package com.islamsenegal.history

import com.islamsenegal.player.PlaybackObservation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.time.TimeSource

class ListeningPositionRecorder(
    private val resumePosition: suspend (Int) -> Long,
    private val save: suspend (PlaybackObservation) -> Unit,
    private val seekTo: (Long) -> Unit,
    private val monotonicMs: () -> Long = TimeSource.Monotonic.markNow().let { origin -> { origin.elapsedNow().inWholeMilliseconds } },
) {
    fun start(
        events: Flow<PlaybackObservation>,
        scope: CoroutineScope,
    ) = scope.launch {
        var previous: PlaybackObservation? = null
        var pendingResume = false
        var lastSaveTime = 0L
        var latest: PlaybackObservation? = null
        var seekVersion = 0L
        // Keep observing occurrence changes and user seeks while a database lookup or save is suspended.
        val observations =
            events.onEach {
                val last = latest
                // The first sample of a load is itself a discontinuity, not a user seek.
                if (it.discontinuity && last?.occurrence == it.occurrence && last.track.id == it.track.id) seekVersion++
                latest = it
            }
        observations.buffer().collect { sample ->
            val now = monotonicMs()
            val last = previous
            if (last?.occurrence != sample.occurrence || last.track.id != sample.track.id) {
                if (last != null && !pendingResume) saveKnownPosition(last)
                previous = sample
                lastSaveTime = now
                val lookupSeekVersion = seekVersion
                val position = if (sample.track.id == 0) 0 else resumePosition(sample.track.id)
                val current = latest
                // Platform prepositioning can already be playing by the first 250 ms observation.
                val needsSeek = sample.track.id != 0 && seekVersion == lookupSeekVersion && abs(sample.positionMs - position) > 250
                pendingResume = needsSeek && position > 0
                if (needsSeek && current?.occurrence == sample.occurrence && current.track.id == sample.track.id) seekTo(position)
                // Controllers publish a zero-position discontinuity before the resume seek.
                return@collect
            }

            if (pendingResume) {
                // iOS also publishes the old position while its asynchronous seek is in flight.
                if ((sample.discontinuity && sample.positionMs > 0) || sample.playing) {
                    pendingResume = false
                    lastSaveTime = now
                } else {
                    return@collect
                }
            }

            if (sample.discontinuity ||
                sample.completed ||
                (last.playing && !sample.playing) ||
                (sample.playing && now - lastSaveTime >= 15_000)
            ) {
                saveKnownPosition(sample)
                lastSaveTime = now
            }
            previous = sample
        }
    }

    private suspend fun saveKnownPosition(sample: PlaybackObservation) {
        if (sample.track.id != 0 && (sample.durationMs > 0 || sample.completed)) {
            save(if (sample.completed) sample.copy(positionMs = 0) else sample)
        }
    }
}

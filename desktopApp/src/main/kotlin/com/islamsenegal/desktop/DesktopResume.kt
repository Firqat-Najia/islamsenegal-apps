package com.islamsenegal.desktop

import com.islamsenegal.player.PlaybackObservation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit
import java.util.prefs.BackingStoreException
import java.util.prefs.Preferences

internal const val MIN_RESUME_POSITION_MS = 5_000L

internal data class ResumeCheckpoint(
    val trackId: Int,
    val title: String,
    val positionMs: Long,
) {
    fun encode(): String = "$trackId\n$positionMs\n$title"

    companion object {
        fun decode(value: String): ResumeCheckpoint? {
            val parts = value.split('\n', limit = 3)
            if (parts.size != 3) return null
            val trackId = parts[0].toIntOrNull()?.takeIf { it > 0 } ?: return null
            val positionMs = parts[1].toLongOrNull()?.takeIf { it >= MIN_RESUME_POSITION_MS } ?: return null
            return ResumeCheckpoint(trackId, parts[2], positionMs)
        }
    }
}

internal class DesktopResume(
    private val preferences: Preferences?,
    private val nanoTime: () -> Long = System::nanoTime,
) {
    private val _checkpoint = MutableStateFlow(preferences?.get(KEY, "")?.let(ResumeCheckpoint::decode))
    val checkpoint = _checkpoint.asStateFlow()
    private var occurrenceThatPlayed: Long? = null
    private var wasPlaying = false
    private var lastSave = nanoTime()
    private var lastWritten = _checkpoint.value

    @Synchronized
    fun observe(sample: PlaybackObservation) {
        if (sample.playing) occurrenceThatPlayed = sample.occurrence
        if (occurrenceThatPlayed != sample.occurrence) return
        val paused = wasPlaying && !sample.playing
        wasPlaying = sample.playing
        if (sample.completed || (sample.positionMs == 0L && sample.discontinuity)) {
            forget(sample.track.id)
            return
        }
        if (sample.track.id <= 0 || sample.positionMs >= sample.durationMs) return
        // A few seconds in is not worth a "Continue listening" shortcut that would read 0:00. Back
        // at the start of the saved track, its older position no longer applies.
        if (sample.positionMs < MIN_RESUME_POSITION_MS) {
            forget(sample.track.id)
            return
        }

        _checkpoint.value = ResumeCheckpoint(sample.track.id, sample.track.title.take(512), sample.positionMs)
        if (paused || sample.discontinuity || nanoTime() - lastSave >= TimeUnit.SECONDS.toNanos(10)) write()
    }

    @Synchronized
    fun forget(trackId: Int) {
        if (_checkpoint.value?.trackId == trackId) {
            _checkpoint.value = null
            write()
        }
    }

    @Synchronized
    fun write() {
        val current = _checkpoint.value
        if (preferences == null || current == lastWritten) return
        try {
            if (current == null) preferences.remove(KEY) else preferences.put(KEY, current.encode())
            preferences.flush()
            lastWritten = current
            lastSave = nanoTime()
        } catch (_: BackingStoreException) {
            // The session keeps playing if local preferences cannot be written.
        } catch (_: SecurityException) {
            // The session keeps playing if local preferences cannot be written.
        }
    }

    companion object {
        private const val KEY = "unfinished-track"
    }
}

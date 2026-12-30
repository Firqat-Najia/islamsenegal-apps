package com.islamsenegal.player

import com.islamsenegal.data.models.webAddress
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.PrefsKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AudioQuality {
    STANDARD,
    HIGH,
}

class AudioQualitySettings(
    private val preferences: AppPreferences,
) {
    private val _quality =
        MutableStateFlow(
            if (preferences.getBoolean(PrefsKeys.HIGH_AUDIO_QUALITY, false)) AudioQuality.HIGH else AudioQuality.STANDARD,
        )
    val quality = _quality.asStateFlow()

    fun setQuality(quality: AudioQuality) {
        preferences.putBoolean(PrefsKeys.HIGH_AUDIO_QUALITY, quality == AudioQuality.HIGH)
        _quality.value = quality
    }
}

data class AudioSource(
    val url: String,
    val requestedQuality: AudioQuality,
    val actualQuality: String,
) {
    val isLocal: Boolean get() = actualQuality == "offline"
}

/** The stream for [quality]. Its url is empty when the track has no http(s) address to play. */
fun selectAudioSource(
    audioUrl: String?,
    sdAudioUrl: String?,
    quality: AudioQuality,
): AudioSource {
    val standard = if (quality == AudioQuality.STANDARD) webAddress(sdAudioUrl) else null
    return if (standard != null) {
        AudioSource(standard, quality, "standard")
    } else {
        AudioSource(webAddress(audioUrl).orEmpty(), quality, "original")
    }
}

/** What a player opens: the file of a download, else the stream. Only a download is an offline source. */
fun PlayerTrack.audioSource(
    quality: AudioQuality,
    findDownload: (Int) -> String? = { null },
    fileExists: (String) -> Boolean = { true },
): AudioSource {
    val file = localFilePath?.takeIf(fileExists) ?: findDownload(id) ?: return selectAudioSource(audioUrl, sdAudioUrl, quality)
    return AudioSource(file, quality, "offline")
}

fun queuedSourceUpdates(
    tracks: List<PlayerTrack>,
    currentIndex: Int,
    quality: AudioQuality,
    findDownload: (Int) -> String?,
    fileExists: (String) -> Boolean = { true },
): Map<Int, AudioSource> =
    tracks.indices.filter { it != currentIndex }.associateWith { tracks[it].audioSource(quality, findDownload, fileExists) }

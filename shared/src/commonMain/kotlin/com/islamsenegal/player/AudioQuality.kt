package com.islamsenegal.player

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

fun selectAudioSource(
    audioUrl: String,
    sdAudioUrl: String?,
    quality: AudioQuality,
): AudioSource =
    when {
        audioUrl.startsWith("/") || audioUrl.startsWith("file:") -> AudioSource(audioUrl, quality, "offline")
        quality == AudioQuality.STANDARD && !sdAudioUrl.isNullOrBlank() -> AudioSource(sdAudioUrl, quality, "standard")
        else -> AudioSource(audioUrl, quality, "original")
    }

fun PlayerTrack.audioSource(
    quality: AudioQuality,
    findDownload: (Int) -> String? = { null },
): AudioSource {
    val source = selectAudioSource(audioUrl, sdAudioUrl, quality)
    if (source.isLocal) return source

    val localFilePath = findDownload(id) ?: return source
    return selectAudioSource(localFilePath, null, quality)
}

fun queuedSourceUpdates(
    tracks: List<PlayerTrack>,
    currentIndex: Int,
    quality: AudioQuality,
    findDownload: (Int) -> String?,
): Map<Int, AudioSource> = tracks.indices.filter { it != currentIndex }.associateWith { tracks[it].audioSource(quality, findDownload) }

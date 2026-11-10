package com.islamsenegal.player

class PlaybackStartMetrics(
    private val logEvent: (String, Map<String, String>) -> Unit,
    private val networkType: () -> String,
) {
    private var pendingSource: AudioSource? = null

    fun selectSource(source: AudioSource?) {
        pendingSource = source
    }

    fun onIsPlaying(playing: Boolean) {
        if (!playing) return
        val source = pendingSource ?: return
        pendingSource = null
        logEvent(
            "audio_playback_start",
            mapOf(
                "network_type" to networkType(),
                "requested_quality" to if (source.requestedQuality == AudioQuality.HIGH) "high" else "standard",
                "actual_quality" to source.actualQuality,
                "source" to if (source.isLocal) "download" else "stream",
            ),
        )
    }
}

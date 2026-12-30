package com.islamsenegal.player

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Track
import com.islamsenegal.data.models.webAddress

data class PlayerTrack(
    val id: Int,
    val title: String,
    val artist: String,
    val audioUrl: String,
    val artworkUrl: String?,
    val durationMs: Long = 0L,
    val sdAudioUrl: String? = null,
    val description: String? = null,
    /** The file of a download, read from the downloads table: nothing received from the API fills it. */
    val localFilePath: String? = null,
)

enum class RepeatMode {
    OFF,
    ONE,
    ALL,
}

enum class PlayerState {
    IDLE,
    LOADING,
    READY,
    ENDED,
    ERROR,
}

data class PlayerError(
    val message: String,
    val code: Int = 0,
)

fun AudioTrack.toPlayerTrack(localFilePath: String? = null): PlayerTrack =
    PlayerTrack(
        id = id ?: 0,
        title = title ?: "",
        artist = authorDisplayName ?: "",
        audioUrl = webAddress(audioUrl).orEmpty(),
        sdAudioUrl = webAddress(sdAudioUrl),
        artworkUrl = artworkUrl,
        localFilePath = localFilePath,
        // The API sends durations in milliseconds.
        durationMs = duration?.toLong() ?: 0L,
        description = plainDescription(description),
    )

fun Track.toPlayerTrack(
    fallbackArtwork: String? = null,
    localFilePath: String? = null,
    artist: String = "",
): PlayerTrack =
    PlayerTrack(
        id = id ?: 0,
        title = title ?: "",
        artist = artist,
        audioUrl = webAddress(audioUrl).orEmpty(),
        sdAudioUrl = webAddress(sdAudioUrl),
        artworkUrl = webAddress(imageUrl) ?: webAddress(fallbackArtwork),
        localFilePath = localFilePath,
        durationMs = duration?.toLong() ?: 0L,
        description = plainDescription(description),
    )

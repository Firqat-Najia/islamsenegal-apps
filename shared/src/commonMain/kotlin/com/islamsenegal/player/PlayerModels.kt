package com.islamsenegal.player

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Track

data class PlayerTrack(
    val id: Int,
    val title: String,
    val artist: String,
    val audioUrl: String,
    val artworkUrl: String?,
    val durationMs: Long = 0L,
    val sdAudioUrl: String? = null,
    val description: String? = null,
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
        audioUrl = localFilePath ?: audioUrl ?: "",
        sdAudioUrl = sdAudioUrl,
        artworkUrl = imageUrl ?: author?.photo,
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
        audioUrl = localFilePath ?: audioUrl ?: "",
        sdAudioUrl = sdAudioUrl,
        artworkUrl = imageUrl ?: fallbackArtwork,
        durationMs = duration?.toLong() ?: 0L,
        description = plainDescription(description),
    )

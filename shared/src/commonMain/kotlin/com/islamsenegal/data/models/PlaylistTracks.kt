package com.islamsenegal.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PlaylistTracks(
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("track_count") val trackCount: Int? = null,
    @SerialName("playlist_tracks") val tracks: List<Track> = emptyList(),
    val id: Int? = null,
    val title: String? = null,
    val duration: Int? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

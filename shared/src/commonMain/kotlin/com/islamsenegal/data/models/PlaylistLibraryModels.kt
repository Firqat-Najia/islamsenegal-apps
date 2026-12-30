package com.islamsenegal.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PlaylistSummary(
    val id: Int,
    val title: String,
    @Serializable(with = WebAddressSerializer::class)
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("track_count") val trackCount: Int,
    @SerialName("duration_ms") val durationMs: Long? = null,
)

@Serializable
data class PlayablePlaylist(
    val title: String,
    val description: String? = null,
    @Serializable(with = WebAddressSerializer::class)
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("track_count") val trackCount: Int,
    @SerialName("duration_ms") val durationMs: Long? = null,
    val tracks: List<AudioTrack>,
)

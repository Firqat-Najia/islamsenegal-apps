package com.islamsenegal.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AudioTrack(
    val id: Int? = null,
    val title: String? = null,
    val description: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("audio_url") val audioUrl: String? = null,
    @SerialName("sd_audio_url") val sdAudioUrl: String? = null,
    val duration: Int? = null,
    @SerialName("playback_count") val playbackCount: Int? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("download_count") val downloadCount: Int? = null,
    val category: Category? = null,
    @SerialName("soundcloud_id") val soundcloudId: Int? = null,
    val author: Author? = null,
    val authors: List<Author>? = null,
) {
    val authorDisplayName: String?
        get() = authors?.mapNotNull { it.fullname }?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: author?.fullname
}

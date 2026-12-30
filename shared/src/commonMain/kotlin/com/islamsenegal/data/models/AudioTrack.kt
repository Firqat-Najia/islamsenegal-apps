package com.islamsenegal.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AudioTrack(
    val id: Int? = null,
    val title: String? = null,
    val description: String? = null,
    @Serializable(with = WebAddressSerializer::class)
    @SerialName("image_url") val imageUrl: String? = null,
    @Serializable(with = WebAddressSerializer::class)
    @SerialName("audio_url") val audioUrl: String? = null,
    @Serializable(with = WebAddressSerializer::class)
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
    /** The image shown for the track: its own, else its author's photo. */
    val artworkUrl: String?
        get() = webAddress(imageUrl) ?: webAddress(author?.photo)

    val authorDisplayName: String?
        get() = authors?.mapNotNull { it.fullname }?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: author?.fullname
}

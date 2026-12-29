package com.islamsenegal.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Track(
    @Serializable(with = WebAddressSerializer::class)
    @SerialName("audio_url") val audioUrl: String? = null,
    @Serializable(with = WebAddressSerializer::class)
    @SerialName("sd_audio_url") val sdAudioUrl: String? = null,
    @Serializable(with = WebAddressSerializer::class)
    @SerialName("image_url") val imageUrl: String? = null,
    val id: Int? = null,
    val title: String? = null,
    val duration: Int? = null,
    val description: String? = null,
    @SerialName("duration_rendered") val durationRendered: String? = null,
)

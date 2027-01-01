package com.islamsenegal.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Playlist(
    val id: Int? = null,
    val title: String? = null,
    val name: String? = null,
    val slug: String? = null,
    @Serializable(with = WebAddressSerializer::class)
    @SerialName("cover_url") val coverUrl: String? = null,
    val description: String? = null,
    val duration: Int? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("track_count") val trackCount: Int? = null,
)

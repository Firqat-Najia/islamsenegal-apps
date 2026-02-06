package com.islamsenegal.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Author(
    val id: Int? = null,
    val fullname: String? = null,
    val bio: String? = null,
    val photo: String? = null,
    val cover: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val status: Boolean? = null,
    @SerialName("is_featured") val isFeatured: Boolean? = null
)

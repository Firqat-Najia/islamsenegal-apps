package com.islamsenegal.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Category(
    val id: Int? = null,
    val name: String? = null,
    val description: String? = null,
    val icon: String? = null,
    val cover: String? = null,
    @SerialName("is_active") val isActive: Boolean? = null,
    @SerialName("is_featured") val isFeatured: Boolean? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

package com.islamsenegal.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Post(
    val id: Int = 0,
    val date: String? = null,
    val link: String? = null,
    val title: PostTitle? = null,
    val content: PostContent? = null,
    val excerpt: PostExcerpt? = null,
    val meta: PostMeta? = null,
    val categories: List<Int> = emptyList(),
    val tags: List<Int> = emptyList(),
    val sticky: Boolean = false,
    @SerialName("_embedded") val embedded: PostEmbedded? = null,
    val authors: List<PostAuthor> = emptyList(),
)

@Serializable
data class PostTitle(
    val rendered: String? = null,
)

@Serializable
data class PostContent(
    val rendered: String? = null,
    val raw: String? = null,
)

@Serializable
data class PostExcerpt(
    val rendered: String? = null,
)

@Serializable
data class PostMeta(
    @SerialName("up_vote") val vote: Int = 0,
    @SerialName("view_counter") val viewCounter: Int = 0,
    @SerialName("like_counter") val likeCounter: Int = 0,
)

@Serializable
data class PostEmbedded(
    @SerialName("wp:featuredmedia") val featuredMedia: List<FeaturedMedia> = emptyList(),
    @SerialName("wp:term") val wpTerm: List<List<WPTerm>> = emptyList(),
    val author: List<EmbeddedAuthor> = emptyList(),
)

@Serializable
data class FeaturedMedia(
    val id: Int? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    @SerialName("media_details") val mediaDetails: MediaDetails? = null,
)

@Serializable
data class MediaDetails(
    val width: Int? = null,
    val height: Int? = null,
    val sizes: MediaSizes? = null,
)

@Serializable
data class MediaSizes(
    val thumbnail: MediaSize? = null,
    val medium: MediaSize? = null,
    @SerialName("medium_large") val mediumLarge: MediaSize? = null,
    val large: MediaSize? = null,
    val full: MediaSize? = null,
)

@Serializable
data class MediaSize(
    @SerialName("source_url") val sourceUrl: String? = null,
    val width: Int? = null,
    val height: Int? = null,
)

@Serializable
data class WPTerm(
    val id: Int? = null,
    val name: String? = null,
    @SerialName("user_url") val userUrl: String? = null,
)

@Serializable
data class EmbeddedAuthor(
    val id: Int? = null,
    val name: String? = null,
    @SerialName("avatar_urls") val avatarUrls: Map<String, String> = emptyMap(),
)

@Serializable
data class PostAuthor(
    @SerialName("term_id") val userId: String? = null,
    @SerialName("display_name") val name: String? = null,
)

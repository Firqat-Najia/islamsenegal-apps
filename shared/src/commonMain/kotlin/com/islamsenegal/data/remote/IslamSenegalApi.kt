package com.islamsenegal.data.remote

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.PaginatedResponse
import com.islamsenegal.data.models.PlayablePlaylist
import com.islamsenegal.data.models.Playlist
import com.islamsenegal.data.models.PlaylistSummary
import com.islamsenegal.data.models.Post
import com.islamsenegal.data.models.WrittenFatawaHome
import com.islamsenegal.data.models.WrittenFatwa
import com.islamsenegal.data.models.WrittenFatwaSummary
import com.islamsenegal.data.models.WrittenFatwaThemeDetail
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart

open class IslamSenegalApi(
    private val client: HttpClient,
    private val baseUrl: String = DEFAULT_BASE_URL,
) {
    companion object {
        const val DEFAULT_BASE_URL = "https://app.islamsenegal.com/api/"
        private const val TOTAL_PAGES_HEADER = "X-IS-TotalPages"
        private const val TOTAL_ITEMS_HEADER = "X-IS-Total"
    }

    // --- Single track ---

    open suspend fun fetchTrack(id: Int): AudioTrack = client.get("${baseUrl}track/$id") { expectSuccess = true }.body()

    // --- Notification token ---

    open suspend fun registerNotificationToken(
        token: String,
        platform: String,
    ) {
        client.post("${baseUrl}notification-token/create") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("token" to token, "platform" to platform))
        }
    }

    // --- Audio tracks ---

    open suspend fun searchTracks(
        query: String,
        page: Int,
    ): PaginatedResponse<AudioTrack> {
        val response: HttpResponse =
            client.get("${baseUrl}track/search") {
                parameter("term", query)
                parameter("page", page)
            }
        return paginatedResponse(response, page)
    }

    open suspend fun fetchLatestTracks(page: Int): PaginatedResponse<AudioTrack> {
        val response: HttpResponse =
            client.get("${baseUrl}track/latest") {
                expectSuccess = true
                parameter("page", page)
            }
        return paginatedResponse(response, page)
    }

    open suspend fun fetchPlaylistLibrary(
        page: Int,
        title: String,
    ): PaginatedResponse<PlaylistSummary> {
        val response =
            client.get("${baseUrl}playlist/library") {
                expectSuccess = true
                parameter("page", page)
                if (title.isNotEmpty()) parameter("q", title)
            }
        return paginatedResponse(response, page)
    }

    open suspend fun fetchPromotedPlaylists(page: Int): PaginatedResponse<PlaylistSummary> {
        val response =
            client.get("${baseUrl}playlist/promoted") {
                expectSuccess = true
                parameter("page", page)
            }
        return paginatedResponse(response, page)
    }

    open suspend fun fetchPlayablePlaylist(id: Int): PlayablePlaylist =
        client
            .get("${baseUrl}playlist/$id/tracks") {
                expectSuccess = true
            }.body()

    // --- Playlists ---

    open suspend fun fetchPlaylists(page: Int): PaginatedResponse<Playlist> {
        val response: HttpResponse =
            client.get("${baseUrl}playlist") {
                parameter("page", page)
            }
        return paginatedResponse(response, page)
    }

    open suspend fun fetchQuranReciters(page: Int): PaginatedResponse<Playlist> {
        val response: HttpResponse =
            client.get("${baseUrl}playlist/tag/1") {
                expectSuccess = true
                parameter("page", page)
            }
        return paginatedResponse(response, page)
    }

    open suspend fun fetchFatawaCategories(): List<Playlist> =
        client
            .get("${baseUrl}tag/category/10") {
                expectSuccess = true
            }.body()

    open suspend fun fetchFatawaDetails(
        tagId: Int,
        page: Int,
    ): PaginatedResponse<AudioTrack> {
        val response: HttpResponse =
            client.get("${baseUrl}track/category/10/tag/$tagId") {
                expectSuccess = true
                parameter("page", page)
            }
        return paginatedResponse(response, page)
    }

    // --- Written fatawa ---

    open suspend fun fetchWrittenFatawasHome(): WrittenFatawaHome = client.get("${baseUrl}fatawas/home") { expectSuccess = true }.body()

    open suspend fun fetchWrittenFatwaTheme(slug: String): WrittenFatwaThemeDetail =
        client.get("${baseUrl}fatawas/themes/${slug.encodeURLPathPart()}") { expectSuccess = true }.body()

    open suspend fun fetchWrittenFatwaThemeQuestions(
        slug: String,
        page: Int,
    ): PaginatedResponse<WrittenFatwaSummary> {
        val response =
            client.get("${baseUrl}fatawas/themes/${slug.encodeURLPathPart()}/questions") {
                expectSuccess = true
                parameter("page", page)
            }
        return paginatedResponse(response, page)
    }

    open suspend fun searchWrittenFatawas(
        query: String,
        page: Int,
    ): PaginatedResponse<WrittenFatwaSummary> {
        val response =
            client.get("${baseUrl}fatawas/search") {
                expectSuccess = true
                parameter("q", query)
                parameter("page", page)
            }
        return paginatedResponse(response, page)
    }

    open suspend fun fetchWrittenFatwa(id: Int): WrittenFatwa =
        client.get("${baseUrl}fatawas/questions/$id") { expectSuccess = true }.body()

    // --- WordPress posts ---

    open suspend fun fetchPosts(
        categories: String,
        page: Int,
    ): List<Post> =
        client
            .get("${baseUrl}wp-json/wp/v2/posts") {
                parameter("categories", categories)
                parameter("page", page)
                parameter("_embed", "1")
            }.body()

    open suspend fun fetchPostBySlug(slug: String): List<Post> =
        client
            .get("${baseUrl}wp-json/wp/v2/posts") {
                parameter("slug", slug)
                parameter("_embed", "1")
            }.body()

    open suspend fun searchPosts(
        query: String,
        page: Int,
    ): List<Post> =
        client
            .get("${baseUrl}wp-json/wp/v2/posts") {
                parameter("search", query)
                parameter("page", page)
                parameter("_embed", "1")
            }.body()

    open suspend fun fetchFeaturedPost(): List<Post> =
        client
            .get("${baseUrl}wp-json/wp/v2/posts") {
                parameter("per_page", "1")
                parameter("sticky", true)
                parameter("_embed", "1")
            }.body()

    open suspend fun getRelatedPosts(categories: String): List<Post> =
        client
            .get("${baseUrl}wp-json/wp/v2/posts") {
                parameter("categories", categories)
                parameter("per_page", "5")
                parameter("_embed", "1")
            }.body()

    // --- Post interactions ---

    open suspend fun postComment(
        postId: Int,
        author: String,
        content: String,
        authorName: String,
        authorUrl: String,
    ): Post =
        client
            .post("${baseUrl}wp-json/wp/v2/comments") {
                contentType(ContentType.Application.Json)
                setBody(
                    mapOf(
                        "post" to postId.toString(),
                        "author" to author,
                        "content" to content,
                        "author_name" to authorName,
                        "author_url" to authorUrl,
                    ),
                )
            }.body()

    open suspend fun incrementViewCounter(postId: Int): Post =
        client
            .post("${baseUrl}wp-json/wp/v2/posts/$postId") {
                contentType(ContentType.Application.Json)
                setBody(mapOf("view_counter" to "1"))
            }.body()

    open suspend fun makeVote(
        postId: Int,
        upVote: Int,
    ): Post =
        client
            .post("${baseUrl}wp-json/wp/v2/posts/$postId") {
                contentType(ContentType.Application.Json)
                setBody(mapOf("up_vote" to upVote.toString()))
            }.body()

    // --- Pagination helper ---

    private suspend inline fun <reified T> paginatedResponse(
        response: HttpResponse,
        currentPage: Int,
    ): PaginatedResponse<T> {
        val totalPages = response.headers[TOTAL_PAGES_HEADER]?.toIntOrNull() ?: 1
        val items: List<T> = response.body()
        return PaginatedResponse(
            items = items,
            totalPages = totalPages,
            currentPage = currentPage,
            totalItems = response.headers[TOTAL_ITEMS_HEADER]?.toIntOrNull() ?: 0,
        )
    }
}

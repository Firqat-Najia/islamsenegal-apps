package com.islamsenegal.data.remote

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.PaginatedResponse
import com.islamsenegal.data.models.Playlist
import com.islamsenegal.data.models.PlaylistTracks
import com.islamsenegal.data.models.Post
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType

class IslamSenegalApi(private val client: HttpClient) {

    companion object {
        private const val BASE_URL = "https://app.islamsenegal.com/api/"
        private const val TOTAL_PAGES_HEADER = "X-IS-TotalPages"
    }

    // --- Audio tracks ---

    suspend fun fetchLatestTracks(page: Int): PaginatedResponse<AudioTrack> {
        val response: HttpResponse = client.get("${BASE_URL}track/latest") {
            parameter("page", page)
        }
        return paginatedResponse(response, page)
    }

    // --- Playlists ---

    suspend fun fetchPlaylists(page: Int): PaginatedResponse<Playlist> {
        val response: HttpResponse = client.get("${BASE_URL}playlist") {
            parameter("page", page)
        }
        return paginatedResponse(response, page)
    }

    suspend fun fetchQuranReciters(page: Int): PaginatedResponse<Playlist> {
        val response: HttpResponse = client.get("${BASE_URL}playlist/tag/1") {
            parameter("page", page)
        }
        return paginatedResponse(response, page)
    }

    suspend fun fetchFatawaCategories(): List<Playlist> {
        return client.get("${BASE_URL}tag/category/10").body()
    }

    suspend fun fetchFatawaDetails(tagId: Int, page: Int): PaginatedResponse<AudioTrack> {
        val response: HttpResponse = client.get("${BASE_URL}track/category/10/tag/$tagId") {
            parameter("page", page)
        }
        return paginatedResponse(response, page)
    }

    suspend fun fetchPlaylistTracks(playlistId: Int, page: Int): PlaylistTracks {
        return client.get("${BASE_URL}playlist/$playlistId") {
            parameter("page", page)
        }.body()
    }

    // --- WordPress posts ---

    suspend fun fetchPosts(categories: String, page: Int): List<Post> {
        return client.get("${BASE_URL}wp-json/wp/v2/posts") {
            parameter("categories", categories)
            parameter("page", page)
            parameter("_embed", "1")
        }.body()
    }

    suspend fun fetchPostBySlug(slug: String): List<Post> {
        return client.get("${BASE_URL}wp-json/wp/v2/posts") {
            parameter("slug", slug)
            parameter("_embed", "1")
        }.body()
    }

    suspend fun searchPosts(query: String, page: Int): List<Post> {
        return client.get("${BASE_URL}wp-json/wp/v2/posts") {
            parameter("search", query)
            parameter("page", page)
            parameter("_embed", "1")
        }.body()
    }

    suspend fun fetchFeaturedPost(): List<Post> {
        return client.get("${BASE_URL}wp-json/wp/v2/posts") {
            parameter("per_page", "1")
            parameter("sticky", true)
            parameter("_embed", "1")
        }.body()
    }

    suspend fun getRelatedPosts(categories: String): List<Post> {
        return client.get("${BASE_URL}wp-json/wp/v2/posts") {
            parameter("categories", categories)
            parameter("per_page", "5")
            parameter("_embed", "1")
        }.body()
    }

    // --- Post interactions ---

    suspend fun postComment(
        postId: Int,
        author: String,
        content: String,
        authorName: String,
        authorUrl: String
    ): Post {
        return client.post("${BASE_URL}wp-json/wp/v2/comments") {
            contentType(ContentType.Application.Json)
            setBody(mapOf(
                "post" to postId.toString(),
                "author" to author,
                "content" to content,
                "author_name" to authorName,
                "author_url" to authorUrl
            ))
        }.body()
    }

    suspend fun incrementViewCounter(postId: Int): Post {
        return client.post("${BASE_URL}wp-json/wp/v2/posts/$postId") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("view_counter" to "1"))
        }.body()
    }

    suspend fun makeVote(postId: Int, upVote: Int): Post {
        return client.post("${BASE_URL}wp-json/wp/v2/posts/$postId") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("up_vote" to upVote.toString()))
        }.body()
    }

    // --- Pagination helper ---

    private suspend inline fun <reified T> paginatedResponse(
        response: HttpResponse,
        currentPage: Int
    ): PaginatedResponse<T> {
        val totalPages = response.headers[TOTAL_PAGES_HEADER]?.toIntOrNull() ?: 1
        val items: List<T> = response.body()
        return PaginatedResponse(
            items = items,
            totalPages = totalPages,
            currentPage = currentPage
        )
    }
}

package com.islamsenegal.data.repository

import com.islamsenegal.data.models.Post
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.util.AppException
import com.islamsenegal.util.AppResult
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import kotlinx.serialization.SerializationException

class PostRepository(private val api: IslamSenegalApi) {

    suspend fun getPosts(categoryId: String, page: Int): AppResult<List<Post>> {
        return safeApiCall { api.fetchPosts(categoryId, page) }
    }

    suspend fun searchPosts(query: String, page: Int): AppResult<List<Post>> {
        return safeApiCall { api.searchPosts(query, page) }
    }

    suspend fun getPostBySlug(slug: String): AppResult<List<Post>> {
        return safeApiCall { api.fetchPostBySlug(slug) }
    }

    suspend fun getFeaturedPost(): AppResult<List<Post>> {
        return safeApiCall { api.fetchFeaturedPost() }
    }

    suspend fun getRelatedPosts(categoryId: String): AppResult<List<Post>> {
        return safeApiCall { api.getRelatedPosts(categoryId) }
    }

    suspend fun postComment(
        postId: Int,
        author: String,
        content: String,
        authorName: String,
        authorUrl: String
    ): AppResult<Post> {
        return safeApiCall { api.postComment(postId, author, content, authorName, authorUrl) }
    }

    suspend fun incrementViewCounter(postId: Int): AppResult<Post> {
        return safeApiCall { api.incrementViewCounter(postId) }
    }

    suspend fun vote(postId: Int, value: Int): AppResult<Post> {
        return safeApiCall { api.makeVote(postId, value) }
    }

    private suspend fun <T> safeApiCall(call: suspend () -> T): AppResult<T> {
        return try {
            AppResult.Success(call())
        } catch (e: ClientRequestException) {
            AppResult.Error(AppException.ServerException(e.response.status.value, e.message))
        } catch (e: ServerResponseException) {
            AppResult.Error(AppException.ServerException(e.response.status.value, e.message))
        } catch (e: SerializationException) {
            AppResult.Error(AppException.ParseException(e.message))
        } catch (e: Exception) {
            AppResult.Error(AppException.NetworkException(e.message))
        }
    }
}

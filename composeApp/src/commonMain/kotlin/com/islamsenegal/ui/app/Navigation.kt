@file:Suppress("ktlint:standard:filename")

package com.islamsenegal.ui.app

sealed class Screen(
    val route: String,
) {
    data object Onboarding : Screen("onboarding")

    data object Home : Screen("home")

    data object PlaylistLibrary : Screen("playlists")

    data object PlaylistDetail : Screen("playlists/{playlistId}") {
        fun createRoute(playlistId: Int) = "playlists/$playlistId"
    }

    data object PostDetail : Screen("post/{trackId}") {
        fun createRoute(trackId: Int) = "post/$trackId"
    }

    data object SourateList : Screen("sourate/{playlistId}/{playlistTitle}") {
        fun createRoute(
            playlistId: Int,
            playlistTitle: String,
        ) = "sourate/$playlistId/${playlistTitle.replace("/", "|")}"
    }

    data object FatawaDetails : Screen("fatawa/{tagId}/{categoryName}") {
        fun createRoute(
            tagId: Int,
            categoryName: String,
        ) = "fatawa/$tagId/${categoryName.replace("/", "|")}"
    }

    data object Favorites : Screen("favorites")

    data object Settings : Screen("settings")

    data object About : Screen("about")

    data object YouTube : Screen("youtube/{videoId}") {
        fun createRoute(videoId: String) = "youtube/$videoId"
    }

    data object FullPlayer : Screen("player")

    data object Downloads : Screen("downloads")

    data object Search : Screen("search")
}

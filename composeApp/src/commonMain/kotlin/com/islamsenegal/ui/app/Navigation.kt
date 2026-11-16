@file:Suppress("ktlint:standard:filename")

package com.islamsenegal.ui.app

sealed class Screen(
    val route: String,
) {
    data object Onboarding : Screen("onboarding")

    data object Home : Screen("home")

    data object PlaylistLibrary : Screen("playlists")

    data object PlaylistDetail : Screen("playlists/{playlistId}?fromQuran={fromQuran}") {
        fun createRoute(
            playlistId: Int,
            fromQuran: Boolean = false,
        ) = if (fromQuran) "playlists/$playlistId?fromQuran=true" else "playlists/$playlistId"
    }

    data object PostDetail : Screen("post/{trackId}") {
        fun createRoute(trackId: Int) = "post/$trackId"
    }

    data object FatawaDetails : Screen("fatawa/{tagId}/{categoryName}") {
        fun createRoute(
            tagId: Int,
            categoryName: String,
        ) = "fatawa/$tagId/${categoryName.replace("/", "|")}"
    }

    data object WrittenFatwaTheme : Screen("written/themes/{slug}") {
        fun createRoute(slug: String) = "written/themes/$slug"
    }

    data object WrittenFatwa : Screen("written/{fatwaId}") {
        fun createRoute(id: Int) = "written/$id"
    }

    data object Favorites : Screen("favorites")

    data object History : Screen("history")

    data object Settings : Screen("settings")

    data object About : Screen("about")

    data object YouTube : Screen("youtube/{videoId}") {
        fun createRoute(videoId: String) = "youtube/$videoId"
    }

    data object FullPlayer : Screen("player")

    data object Downloads : Screen("downloads")

    data object WrittenFavorites : Screen("favorites/written")

    data object Search : Screen("search")
}

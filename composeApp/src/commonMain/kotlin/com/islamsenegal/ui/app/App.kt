package com.islamsenegal.ui.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.ui.components.player.MiniPlayerBar
import com.islamsenegal.ui.screens.about.AboutScreen
import com.islamsenegal.ui.screens.fatawa.FatawaDetailsScreen
import com.islamsenegal.ui.screens.fatawa.FatawaDetailsViewModel
import com.islamsenegal.ui.screens.favorites.FavoritesScreen
import com.islamsenegal.ui.screens.home.HomeScreen
import com.islamsenegal.ui.screens.postdetail.PostDetailScreen
import com.islamsenegal.ui.screens.postdetail.PostDetailViewModel
import com.islamsenegal.ui.screens.settings.SettingsScreen
import com.islamsenegal.ui.screens.sourate.SourateListScreen
import com.islamsenegal.ui.screens.sourate.SourateListViewModel
import com.islamsenegal.ui.screens.youtube.YouTubeScreen
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun IslamSenegalApp() {
    val navController = rememberNavController()
    val playerController: AudioPlayerController = koinInject()

    IslamSenegalTheme {
        Scaffold { scaffoldPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(scaffoldPadding)) {
                // Main content takes remaining space
                NavHost(
                    navController = navController,
                    startDestination = Screen.Home.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Screen.Home.route) {
                        HomeScreen(
                            onPlaylistClick = { playlistId, playlistTitle ->
                                navController.navigate(
                                    Screen.SourateList.createRoute(playlistId, playlistTitle)
                                )
                            },
                            onCategoryClick = { tagId, categoryName ->
                                navController.navigate(
                                    Screen.FatawaDetails.createRoute(tagId, categoryName)
                                )
                            },
                            onFavoritesClick = {
                                navController.navigate(Screen.Favorites.route)
                            },
                            onSettingsClick = {
                                navController.navigate(Screen.Settings.route)
                            },
                            onAboutClick = {
                                navController.navigate(Screen.About.route)
                            }
                        )
                    }

                    composable(
                        route = Screen.SourateList.route,
                        arguments = listOf(
                            navArgument("playlistId") { type = NavType.IntType },
                            navArgument("playlistTitle") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val playlistId = backStackEntry.arguments?.getInt("playlistId") ?: 0
                        val playlistTitle = backStackEntry.arguments?.getString("playlistTitle") ?: ""
                        val viewModel: SourateListViewModel = koinViewModel { parametersOf(playlistId) }

                        SourateListScreen(
                            playlistTitle = playlistTitle,
                            onBack = { navController.popBackStack() },
                            viewModel = viewModel
                        )
                    }

                    composable(
                        route = Screen.FatawaDetails.route,
                        arguments = listOf(
                            navArgument("tagId") { type = NavType.IntType },
                            navArgument("categoryName") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val tagId = backStackEntry.arguments?.getInt("tagId") ?: 0
                        val categoryName = backStackEntry.arguments?.getString("categoryName") ?: ""
                        val viewModel: FatawaDetailsViewModel = koinViewModel { parametersOf(tagId) }

                        FatawaDetailsScreen(
                            categoryName = categoryName,
                            onBack = { navController.popBackStack() },
                            viewModel = viewModel
                        )
                    }

                    composable(
                        route = Screen.PostDetail.route,
                        arguments = listOf(
                            navArgument("trackId") { type = NavType.IntType }
                        )
                    ) { backStackEntry ->
                        val trackId = backStackEntry.arguments?.getInt("trackId") ?: 0
                        val viewModel: PostDetailViewModel = koinViewModel { parametersOf(trackId) }

                        PostDetailScreen(
                            onBack = { navController.popBackStack() },
                            viewModel = viewModel
                        )
                    }

                    composable(Screen.Favorites.route) {
                        FavoritesScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.Settings.route) {
                        SettingsScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.About.route) {
                        AboutScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Screen.YouTube.route,
                        arguments = listOf(
                            navArgument("videoId") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val videoId = backStackEntry.arguments?.getString("videoId") ?: ""
                        YouTubeScreen(
                            videoId = videoId,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                // Mini player bar at the bottom, always visible when playing
                MiniPlayerBar(playerController = playerController)
            }
        }
    }
}

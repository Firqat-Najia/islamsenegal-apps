package com.islamsenegal.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.links.IncomingTrackLinks
import com.islamsenegal.links.LinkRequestHandler
import com.islamsenegal.links.TrackLinkInbox
import com.islamsenegal.links.WebTrackResolver
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.PrefsKeys
import com.islamsenegal.platform.WebsiteViewer
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.toPlayerTrack
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.retry_text
import com.islamsenegal.shared.track_link_error
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.common.RatingController
import com.islamsenegal.ui.components.common.RatingDialog
import com.islamsenegal.ui.components.player.MiniPlayerBar
import com.islamsenegal.ui.screens.about.AboutScreen
import com.islamsenegal.ui.screens.author.AuthorListScreen
import com.islamsenegal.ui.screens.author.AuthorTracksScreen
import com.islamsenegal.ui.screens.author.AuthorTracksViewModel
import com.islamsenegal.ui.screens.category.CategoryListScreen
import com.islamsenegal.ui.screens.category.CategoryTracksScreen
import com.islamsenegal.ui.screens.category.CategoryTracksViewModel
import com.islamsenegal.ui.screens.downloads.DownloadsScreen
import com.islamsenegal.ui.screens.fatawa.FatawaDetailsScreen
import com.islamsenegal.ui.screens.fatawa.FatawaDetailsViewModel
import com.islamsenegal.ui.screens.favorites.FavoritesScreen
import com.islamsenegal.ui.screens.home.HomeScreen
import com.islamsenegal.ui.screens.onboarding.OnboardingScreen
import com.islamsenegal.ui.screens.player.FullPlayerScreen
import com.islamsenegal.ui.screens.playlist.PlaylistDetailScreen
import com.islamsenegal.ui.screens.playlist.PlaylistDetailViewModel
import com.islamsenegal.ui.screens.playlist.PlaylistLibraryScreen
import com.islamsenegal.ui.screens.postdetail.PostDetailScreen
import com.islamsenegal.ui.screens.postdetail.PostDetailViewModel
import com.islamsenegal.ui.screens.search.SearchScreen
import com.islamsenegal.ui.screens.settings.SettingsScreen
import com.islamsenegal.ui.screens.sourate.SourateListScreen
import com.islamsenegal.ui.screens.sourate.SourateListViewModel
import com.islamsenegal.ui.screens.youtube.YouTubeScreen
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamSenegalApp() {
    val navController = rememberNavController()
    val playerController: AudioPlayerController = koinInject()
    val appPreferences: AppPreferences = koinInject()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val themeController = remember { ThemeController(appPreferences) }
    val ratingController = remember { RatingController(appPreferences) }
    var showFullPlayer by remember { mutableStateOf(false) }
    val trackRepository: TrackRepository = koinInject()
    val webTrackResolver: WebTrackResolver = koinInject()
    val websiteViewer: WebsiteViewer = koinInject()
    var failedLink by remember { mutableStateOf<TrackLinkInbox.Request?>(null) }
    val fullPlayerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val linkHandler =
        remember(trackRepository, playerController, navController, webTrackResolver, websiteViewer) {
            LinkRequestHandler(
                inbox = IncomingTrackLinks,
                fetchTrack = { trackRepository.getTrack(it).toPlayerTrack() },
                openHome = {
                    showFullPlayer = false
                    navController.navigate(Screen.Home.route) {
                        popUpTo(navController.graph.id) { inclusive = false }
                    }
                },
                openPlaylist = { id ->
                    showFullPlayer = false
                    navController.navigate(Screen.PlaylistDetail.createRoute(id))
                },
                openPlayer = { track ->
                    playerController.loadTrack(track, playWhenReady = false)
                    showFullPlayer = true
                },
                onFailure = { failedLink = it },
                resolveWebTrack = webTrackResolver::resolve,
                openWebsite = websiteViewer::open,
                dismissWebsite = websiteViewer::dismiss,
            )
        }

    val startDestination =
        remember {
            if (appPreferences.getBoolean(PrefsKeys.ONBOARDING_COMPLETED, false)) {
                Screen.Home.route
            } else {
                Screen.Onboarding.route
            }
        }

    val waitingForOnboarding =
        currentRoute == Screen.Onboarding.route ||
            (currentRoute == null && startDestination == Screen.Onboarding.route)
    LaunchedEffect(waitingForOnboarding) {
        if (!waitingForOnboarding) {
            IncomingTrackLinks.requests.collectLatest { request ->
                if (request != null) {
                    failedLink = null
                    linkHandler.handle(request)
                }
            }
        }
    }

    IslamSenegalTheme(themeController = themeController) {
        if (failedLink != null) {
            AlertDialog(
                onDismissRequest = { failedLink = null },
                text = { Text(stringResource(Res.string.track_link_error)) },
                confirmButton = {
                    TextButton(onClick = {
                        failedLink?.let(IncomingTrackLinks::retry)
                        failedLink = null
                    }) { Text(stringResource(Res.string.retry_text)) }
                },
            )
        }

        androidx.compose.runtime.CompositionLocalProvider(
            LocalRatingController provides ratingController,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(brush = appBackgroundGradient()),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier.weight(1f),
                    ) {
                        composable(Screen.Onboarding.route) {
                            OnboardingScreen(
                                onGetStarted = {
                                    appPreferences.putBoolean(PrefsKeys.ONBOARDING_COMPLETED, true)
                                    navController.navigate(Screen.Home.route) {
                                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                                    }
                                },
                            )
                        }

                        composable(Screen.Home.route) {
                            HomeScreen(
                                onPlaylistsClick = { navController.navigate(Screen.PlaylistLibrary.route) },
                                onPlaylistLibraryItemClick = { navController.navigate(Screen.PlaylistDetail.createRoute(it)) },
                                onPlaylistClick = { playlistId, playlistTitle ->
                                    navController.navigate(
                                        Screen.SourateList.createRoute(playlistId, playlistTitle),
                                    )
                                },
                                onCategoryClick = { tagId, categoryName ->
                                    navController.navigate(
                                        Screen.FatawaDetails.createRoute(tagId, categoryName),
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
                                },
                                onSearchClick = {
                                    navController.navigate(Screen.Search.route)
                                },
                                onExpandPlayerClick = { showFullPlayer = true },
                                playerController = playerController,
                            )
                        }

                        composable(Screen.PlaylistLibrary.route) {
                            PlaylistLibraryScreen(
                                onBack = { navController.popBackStack() },
                                onPlaylistClick = { navController.navigate(Screen.PlaylistDetail.createRoute(it)) },
                            )
                        }

                        composable(
                            route = Screen.PlaylistDetail.route,
                            arguments = listOf(navArgument("playlistId") { type = NavType.IntType }),
                        ) { entry ->
                            val id = entry.arguments?.read { getIntOrNull("playlistId") } ?: return@composable
                            val viewModel: PlaylistDetailViewModel = koinViewModel { parametersOf(id) }
                            PlaylistDetailScreen(
                                playlistId = id,
                                onBack = { navController.popBackStack() },
                                viewModel = viewModel,
                            )
                        }

                        composable(Screen.Search.route) {
                            SearchScreen(
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = Screen.SourateList.route,
                            arguments =
                                listOf(
                                    navArgument("playlistId") { type = NavType.IntType },
                                    navArgument("playlistTitle") { type = NavType.StringType },
                                ),
                        ) { backStackEntry ->
                            val playlistId = backStackEntry.arguments?.read { getIntOrNull("playlistId") } ?: 0
                            val playlistTitle = backStackEntry.arguments?.read { getStringOrNull("playlistTitle") }?.replace("|", "/") ?: ""
                            val viewModel: SourateListViewModel = koinViewModel { parametersOf(playlistId) }

                            SourateListScreen(
                                playlistTitle = playlistTitle,
                                onBack = { navController.popBackStack() },
                                viewModel = viewModel,
                            )
                        }

                        composable(
                            route = Screen.FatawaDetails.route,
                            arguments =
                                listOf(
                                    navArgument("tagId") { type = NavType.IntType },
                                    navArgument("categoryName") { type = NavType.StringType },
                                ),
                        ) { backStackEntry ->
                            val tagId = backStackEntry.arguments?.read { getIntOrNull("tagId") } ?: 0
                            val categoryName = backStackEntry.arguments?.read { getStringOrNull("categoryName") }?.replace("|", "/") ?: ""
                            val viewModel: FatawaDetailsViewModel = koinViewModel { parametersOf(tagId) }

                            FatawaDetailsScreen(
                                categoryName = categoryName,
                                onBack = { navController.popBackStack() },
                                viewModel = viewModel,
                            )
                        }

                        composable(
                            route = Screen.PostDetail.route,
                            arguments =
                                listOf(
                                    navArgument("trackId") { type = NavType.IntType },
                                ),
                        ) { backStackEntry ->
                            val trackId = backStackEntry.arguments?.read { getIntOrNull("trackId") } ?: 0
                            val viewModel: PostDetailViewModel = koinViewModel { parametersOf(trackId) }

                            PostDetailScreen(
                                onBack = { navController.popBackStack() },
                                viewModel = viewModel,
                            )
                        }

                        composable(Screen.Favorites.route) {
                            FavoritesScreen(
                                onBack = { navController.popBackStack() },
                                onPlaylistClick = { navController.navigate(Screen.PlaylistDetail.createRoute(it)) },
                            )
                        }

                        composable(Screen.Settings.route) {
                            SettingsScreen(
                                onBack = { navController.popBackStack() },
                                onDownloadsClick = {
                                    navController.navigate(Screen.Downloads.route)
                                },
                                onAboutClick = {
                                    navController.navigate(Screen.About.route)
                                },
                            )
                        }

                        composable(Screen.About.route) {
                            AboutScreen(
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = Screen.YouTube.route,
                            arguments =
                                listOf(
                                    navArgument("videoId") { type = NavType.StringType },
                                ),
                        ) { backStackEntry ->
                            val videoId = backStackEntry.arguments?.read { getStringOrNull("videoId") } ?: ""
                            YouTubeScreen(
                                videoId = videoId,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(Screen.Downloads.route) {
                            DownloadsScreen(
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(Screen.AuthorList.route) {
                            AuthorListScreen(
                                onAuthorClick = { authorId, authorName ->
                                    navController.navigate(
                                        Screen.AuthorTracks.createRoute(authorId, authorName),
                                    )
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = Screen.AuthorTracks.route,
                            arguments =
                                listOf(
                                    navArgument("authorId") { type = NavType.IntType },
                                    navArgument("authorName") { type = NavType.StringType },
                                ),
                        ) { backStackEntry ->
                            val authorId = backStackEntry.arguments?.read { getIntOrNull("authorId") } ?: 0
                            val authorName =
                                backStackEntry.arguments
                                    ?.read { getStringOrNull("authorName") }
                                    ?.replace("|", "/") ?: ""
                            val viewModel: AuthorTracksViewModel = koinViewModel { parametersOf(authorId) }
                            AuthorTracksScreen(
                                authorName = authorName,
                                onBack = { navController.popBackStack() },
                                viewModel = viewModel,
                            )
                        }

                        composable(Screen.CategoryList.route) {
                            CategoryListScreen(
                                onCategoryClick = { categoryId, categoryName ->
                                    navController.navigate(
                                        Screen.CategoryTracks.createRoute(categoryId, categoryName),
                                    )
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = Screen.CategoryTracks.route,
                            arguments =
                                listOf(
                                    navArgument("categoryId") { type = NavType.IntType },
                                    navArgument("categoryName") { type = NavType.StringType },
                                ),
                        ) { backStackEntry ->
                            val categoryId = backStackEntry.arguments?.read { getIntOrNull("categoryId") } ?: 0
                            val categoryName =
                                backStackEntry.arguments
                                    ?.read { getStringOrNull("categoryName") }
                                    ?.replace("|", "/") ?: ""
                            val viewModel: CategoryTracksViewModel = koinViewModel { parametersOf(categoryId) }
                            CategoryTracksScreen(
                                categoryName = categoryName,
                                onBack = { navController.popBackStack() },
                                viewModel = viewModel,
                            )
                        }
                    }

                    // MiniPlayerBar - shown on non-home, non-onboarding screens
                    if (currentRoute != Screen.Home.route &&
                        currentRoute != Screen.Onboarding.route
                    ) {
                        MiniPlayerBar(
                            playerController = playerController,
                            onExpandClick = { showFullPlayer = true },
                        )
                    }
                }

                if (ratingController.showRatingDialog.value) {
                    RatingDialog(
                        onSubmit = { rating -> ratingController.onRatingSubmitted(rating) },
                        onDismiss = { ratingController.onRatingDismissed() },
                    )
                }
            }

            // Full player modal bottom sheet - accessible from any screen
            if (showFullPlayer) {
                ModalBottomSheet(
                    onDismissRequest = { showFullPlayer = false },
                    sheetState = fullPlayerSheetState,
                    // Wide enough on tablets for the side-by-side player.
                    sheetMaxWidth = 960.dp,
                    dragHandle = null,
                ) {
                    FullPlayerScreen(
                        onCollapse = { showFullPlayer = false },
                    )
                }
            }
        }
    }
}

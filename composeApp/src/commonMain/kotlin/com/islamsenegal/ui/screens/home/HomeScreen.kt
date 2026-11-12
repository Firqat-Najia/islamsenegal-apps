package com.islamsenegal.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.cash.paging.compose.collectAsLazyPagingItems
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.app_name
import com.islamsenegal.shared.search
import com.islamsenegal.shared.settings
import com.islamsenegal.shared.tab_fatawa
import com.islamsenegal.shared.tab_favorites
import com.islamsenegal.shared.tab_home
import com.islamsenegal.shared.tab_quran
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.player.MiniPlayerBar
import com.islamsenegal.ui.screens.fatawa.FatawaListScreen
import com.islamsenegal.ui.screens.favorites.FavoritesTabContent
import com.islamsenegal.ui.screens.playlist.HomePlaylistSection
import com.islamsenegal.ui.screens.playlist.HomePlaylistsViewModel
import com.islamsenegal.ui.screens.postlist.PostListScreen
import com.islamsenegal.ui.screens.quran.QuranListScreen
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onPlaylistsClick: () -> Unit,
    onPlaylistLibraryItemClick: (Int) -> Unit,
    onPlaylistClick: (playlistId: Int, playlistTitle: String) -> Unit,
    onCategoryClick: (tagId: Int, categoryName: String) -> Unit,
    onFavoritesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onSearchClick: () -> Unit = {},
    onExpandPlayerClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    playerController: AudioPlayerController = koinInject(),
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val extended = AppTheme.extendedColors

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.app_name),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(Res.string.search),
                            tint = extended.textSecondary,
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(Res.string.settings),
                            tint = extended.textSecondary,
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
            )
        },
        bottomBar = {
            Column {
                MiniPlayerBar(
                    playerController = playerController,
                    onExpandClick = onExpandPlayerClick,
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier =
                        Modifier
                            .shadow(
                                elevation = 8.dp,
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            ).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = stringResource(Res.string.tab_home),
                            )
                        },
                        label = {
                            Text(
                                stringResource(Res.string.tab_home),
                                fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        alwaysShowLabel = true,
                        colors =
                            NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = extended.tealSurface,
                                unselectedIconColor = extended.textSecondary,
                                unselectedTextColor = extended.textSecondary,
                            ),
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = {
                            Icon(
                                imageVector =
                                    if (selectedTab ==
                                        1
                                    ) {
                                        Icons.AutoMirrored.Filled.MenuBook
                                    } else {
                                        Icons.AutoMirrored.Outlined.MenuBook
                                    },
                                contentDescription = stringResource(Res.string.tab_quran),
                            )
                        },
                        label = {
                            Text(
                                stringResource(Res.string.tab_quran),
                                fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        alwaysShowLabel = true,
                        colors =
                            NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = extended.tealSurface,
                                unselectedIconColor = extended.textSecondary,
                                unselectedTextColor = extended.textSecondary,
                            ),
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 2) Icons.Filled.QuestionAnswer else Icons.Outlined.QuestionAnswer,
                                contentDescription = stringResource(Res.string.tab_fatawa),
                            )
                        },
                        label = {
                            Text(
                                stringResource(Res.string.tab_fatawa),
                                fontWeight = if (selectedTab == 2) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        alwaysShowLabel = true,
                        colors =
                            NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = extended.tealSurface,
                                unselectedIconColor = extended.textSecondary,
                                unselectedTextColor = extended.textSecondary,
                            ),
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 3) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(Res.string.tab_favorites),
                            )
                        },
                        label = {
                            Text(
                                stringResource(Res.string.tab_favorites),
                                fontWeight = if (selectedTab == 3) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        alwaysShowLabel = true,
                        colors =
                            NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = extended.tealSurface,
                                unselectedIconColor = extended.textSecondary,
                                unselectedTextColor = extended.textSecondary,
                            ),
                    )
                }
            }
        },
        containerColor = Color.Transparent,
        modifier = modifier,
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(brush = appBackgroundGradient())
                    .padding(padding),
        ) {
            when (selectedTab) {
                0 -> {
                    val playlistsViewModel: HomePlaylistsViewModel = koinViewModel()
                    val promotions = playlistsViewModel.promotions.collectAsLazyPagingItems()
                    PostListScreen(
                        playlistSection = { HomePlaylistSection(promotions, onPlaylistsClick, onPlaylistLibraryItemClick) },
                        onRefreshPlaylists = promotions::refresh,
                    )
                }
                1 -> QuranListScreen(onPlaylistClick = onPlaylistClick)
                2 -> FatawaListScreen(onCategoryClick = onCategoryClick)
                3 -> FavoritesTabContent(onPlaylistClick = onPlaylistLibraryItemClick)
            }
        }
    }
}

package com.islamsenegal.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import app.cash.paging.compose.collectAsLazyPagingItems
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.app_name
import com.islamsenegal.shared.search
import com.islamsenegal.shared.settings
import com.islamsenegal.shared.tab_fatawa
import com.islamsenegal.shared.tab_home
import com.islamsenegal.shared.tab_library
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
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onPlaylistsClick: () -> Unit,
    onPlaylistLibraryItemClick: (Int) -> Unit,
    onQuranPlaylistClick: (Int) -> Unit,
    onCategoryClick: (tagId: Int, categoryName: String) -> Unit,
    onWrittenThemeClick: (slug: String) -> Unit,
    onWrittenFatwaClick: (id: Int) -> Unit,
    onFavoritesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onWrittenFavoritesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onSearchClick: () -> Unit = {},
    onExpandPlayerClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    playerController: AudioPlayerController = koinInject(),
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val extended = AppTheme.extendedColors

    // Window size, not device model: a tablet in split screen gets the phone bar back.
    BoxWithConstraints(modifier) {
        val useRail = maxWidth >= 600.dp
        val railFreeSides = WindowInsetsSides.Vertical + WindowInsetsSides.End
        Row(Modifier.fillMaxSize()) {
            if (useRail) {
                HomeNavigationRail(selectedTab = selectedTab, onSelect = { selectedTab = it })
            }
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
                        // The rail already keeps clear of the start-side system bars.
                        windowInsets = if (useRail) TopAppBarDefaults.windowInsets.only(railFreeSides) else TopAppBarDefaults.windowInsets,
                    )
                },
                bottomBar = {
                    Column {
                        MiniPlayerBar(
                            playerController = playerController,
                            onExpandClick = onExpandPlayerClick,
                            windowInsets = if (useRail) WindowInsets.navigationBars.only(railFreeSides) else WindowInsets(0),
                        )
                        if (!useRail) {
                            HomeNavigationBar(selectedTab = selectedTab, onSelect = { selectedTab = it })
                        }
                    }
                },
                containerColor = Color.Transparent,
                contentWindowInsets =
                    if (useRail) ScaffoldDefaults.contentWindowInsets.only(railFreeSides) else ScaffoldDefaults.contentWindowInsets,
                modifier = Modifier.weight(1f),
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
                            val saved by playlistsViewModel.savedPromotions.collectAsState()
                            PostListScreen(
                                playlistSection = { HomePlaylistSection(promotions, saved, onPlaylistsClick, onPlaylistLibraryItemClick) },
                                promotionsError = (promotions.loadState.refresh as? LoadState.Error)?.error,
                                onDownloadsClick = onDownloadsClick,
                                onRefreshPlaylists = promotions::refresh,
                            )
                        }
                        1 -> QuranListScreen(onPlaylistClick = onQuranPlaylistClick, onDownloadsClick = onDownloadsClick)
                        2 ->
                            FatawaListScreen(
                                onCategoryClick = onCategoryClick,
                                onWrittenThemeClick = onWrittenThemeClick,
                                onWrittenFatwaClick = onWrittenFatwaClick,
                            )
                        3 ->
                            FavoritesTabContent(
                                onPlaylistClick = onPlaylistLibraryItemClick,
                                onHistoryClick = onHistoryClick,
                                onDownloadsClick = onDownloadsClick,
                                onWrittenFavoritesClick = onWrittenFavoritesClick,
                            )
                    }
                }
            }
        }
    }
}

private class HomeTab(
    val label: StringResource,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
)

private val homeTabs =
    listOf(
        HomeTab(Res.string.tab_home, Icons.Filled.Home, Icons.Outlined.Home),
        HomeTab(Res.string.tab_quran, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
        HomeTab(Res.string.tab_fatawa, Icons.Filled.QuestionAnswer, Icons.Outlined.QuestionAnswer),
        HomeTab(Res.string.tab_library, Icons.Filled.Headphones, Icons.Outlined.Headphones),
    )

@Composable
private fun HomeTabIcon(
    tab: HomeTab,
    selected: Boolean,
) {
    // The label beside it names the tab for screen readers.
    Icon(imageVector = if (selected) tab.selectedIcon else tab.icon, contentDescription = null)
}

@Composable
private fun HomeTabLabel(
    tab: HomeTab,
    selected: Boolean,
) {
    Text(stringResource(tab.label), fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
}

@Composable
private fun HomeNavigationBar(
    selectedTab: Int,
    onSelect: (Int) -> Unit,
) {
    val extended = AppTheme.extendedColors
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
        homeTabs.forEachIndexed { index, tab ->
            val selected = selectedTab == index
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(index) },
                icon = { HomeTabIcon(tab, selected) },
                label = { HomeTabLabel(tab, selected) },
                alwaysShowLabel = true,
                colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        unselectedIconColor = extended.textSecondary,
                        unselectedTextColor = extended.textSecondary,
                    ),
            )
        }
    }
}

@Composable
private fun HomeNavigationRail(
    selectedTab: Int,
    onSelect: (Int) -> Unit,
) {
    val extended = AppTheme.extendedColors
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier =
            Modifier
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                ).clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)),
    ) {
        Spacer(Modifier.weight(1f))
        homeTabs.forEachIndexed { index, tab ->
            val selected = selectedTab == index
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(index) },
                icon = { HomeTabIcon(tab, selected) },
                label = { HomeTabLabel(tab, selected) },
                modifier = Modifier.padding(vertical = 4.dp),
                colors =
                    NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        unselectedIconColor = extended.textSecondary,
                        unselectedTextColor = extended.textSecondary,
                    ),
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

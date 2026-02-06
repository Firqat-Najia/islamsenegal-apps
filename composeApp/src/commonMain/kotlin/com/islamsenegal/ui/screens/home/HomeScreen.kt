package com.islamsenegal.ui.screens.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.app_name
import com.islamsenegal.shared.favorites
import com.islamsenegal.shared.settings
import com.islamsenegal.shared.tab_fatawa
import com.islamsenegal.shared.tab_home
import com.islamsenegal.shared.tab_quran
import com.islamsenegal.ui.screens.fatawa.FatawaListScreen
import com.islamsenegal.ui.screens.postlist.PostListScreen
import com.islamsenegal.ui.screens.quran.QuranListScreen
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onPlaylistClick: (playlistId: Int, playlistTitle: String) -> Unit,
    onCategoryClick: (tagId: Int, categoryName: String) -> Unit,
    onFavoritesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.app_name),
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onFavoritesClick) {
                        Text("\u2665", fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onSettingsClick) {
                        Text("\u2699", fontSize = 20.sp)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Text("\uD83C\uDFE0", fontSize = 20.sp) },
                    label = { Text(stringResource(Res.string.tab_home)) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Text("\uD83D\uDCD6", fontSize = 20.sp) },
                    label = { Text(stringResource(Res.string.tab_quran)) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Text("\u2753", fontSize = 20.sp) },
                    label = { Text(stringResource(Res.string.tab_fatawa)) }
                )
            }
        },
        modifier = modifier
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> PostListScreen()
                1 -> QuranListScreen(onPlaylistClick = onPlaylistClick)
                2 -> FatawaListScreen(onCategoryClick = onCategoryClick)
            }
        }
    }
}

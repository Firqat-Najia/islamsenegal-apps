package com.islamsenegal.ui.screens.fatawa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.PrefsKeys
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.fatawa_choose
import com.islamsenegal.shared.tab_fatawa
import com.islamsenegal.ui.components.common.ContentKind
import com.islamsenegal.ui.components.common.ContentKindSwitch
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.ListDetail
import com.islamsenegal.ui.components.common.ListDetailPane
import com.islamsenegal.ui.components.common.RefreshContent
import com.islamsenegal.ui.components.common.TopicGridItem
import com.islamsenegal.ui.components.common.fatawaTagIcon
import com.islamsenegal.ui.components.shimmer.ShimmerGridItem
import com.islamsenegal.ui.screens.writtenfatawa.WrittenFatawaHomeContent
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The Fatawa tab: audio fatawa or written ones, the reader's last choice kept across launches. */
@Composable
fun FatawaListScreen(
    onCategoryClick: (tagId: Int, categoryName: String) -> Unit,
    onWrittenThemeClick: (slug: String) -> Unit,
    onWrittenFatwaClick: (id: Int) -> Unit,
    modifier: Modifier = Modifier,
    preferences: AppPreferences = koinInject(),
) {
    var kind by remember {
        mutableStateOf(ContentKind.entries.getOrElse(preferences.getInt(PrefsKeys.FATAWA_CONTENT_KIND, 0)) { ContentKind.Audio })
    }
    Column(modifier.fillMaxSize()) {
        ContentKindSwitch(
            selected = kind,
            onSelect = {
                kind = it
                preferences.putInt(PrefsKeys.FATAWA_CONTENT_KIND, it.ordinal)
            },
        )
        when (kind) {
            ContentKind.Audio -> AudioFatawa(onCategoryClick, Modifier.weight(1f))
            ContentKind.Written -> WrittenFatawaHomeContent(onWrittenThemeClick, onWrittenFatwaClick, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AudioFatawa(
    onCategoryClick: (tagId: Int, categoryName: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FatawaListViewModel = koinViewModel(),
) {
    // The category shown beside the list on wide windows: tag id and name.
    var selected by rememberSaveable { mutableStateOf<Pair<Int, String>?>(null) }
    ListDetail(
        selected = selected,
        onSelectedChange = { selected = it },
        onOpen = { (id, name) -> onCategoryClick(id, name) },
        empty = { ErrorView(message = Res.string.fatawa_choose, icon = Icons.Outlined.Forum) },
        modifier = modifier.fillMaxSize(),
        list = { listModifier, onItemClick -> FatawaCategoryList(viewModel, selected?.first, onItemClick, listModifier) },
        detail = { (id, name) ->
            val category: FatawaDetailsViewModel = koinViewModel(key = "fatawa-$id") { parametersOf(id) }
            ListDetailPane(name) { FatawaDetailsContent(category, Modifier.fillMaxSize()) }
        },
    )
}

@Composable
private fun FatawaCategoryList(
    viewModel: FatawaListViewModel,
    selectedId: Int?,
    onItemClick: (Pair<Int, String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = modifier) {
        // Section header
        Text(
            text = stringResource(Res.string.tab_fatawa),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )

        RefreshContent(
            isRefreshing = uiState.categories != null && uiState.isLoading,
            error = uiState.error?.takeIf { uiState.categories != null },
            onRefresh = viewModel::loadCategories,
            onRetry = viewModel::loadCategories,
        ) {
            when {
                uiState.categories == null && uiState.isLoading -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(140.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(6) { ShimmerGridItem() }
                    }
                }

                uiState.categories == null && uiState.error != null -> {
                    ErrorView(
                        error = uiState.error,
                        onRetry = { viewModel.loadCategories() },
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(140.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = uiState.categories.orEmpty(),
                            key = { it.id ?: 0 },
                        ) { category ->
                            TopicGridItem(
                                title = category.title ?: category.name ?: "",
                                icon = fatawaTagIcon(category.id),
                                trackCount = category.trackCount,
                                onClick = { onItemClick((category.id ?: 0) to (category.name ?: category.title ?: "")) },
                                selected = category.id != null && category.id == selectedId,
                            )
                        }
                    }
                }
            }
        }
    }
}

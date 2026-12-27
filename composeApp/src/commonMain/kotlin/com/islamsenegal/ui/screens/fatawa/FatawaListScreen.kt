package com.islamsenegal.ui.screens.fatawa

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.PrefsKeys
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.fatawa_choose
import com.islamsenegal.shared.fatawa_empty
import com.islamsenegal.shared.tracks_count
import com.islamsenegal.ui.components.common.ContentKind
import com.islamsenegal.ui.components.common.ContentKindSwitch
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.ListDetail
import com.islamsenegal.ui.components.common.ListDetailPane
import com.islamsenegal.ui.components.common.RefreshContent
import com.islamsenegal.ui.components.common.ShimmerTopicGridItem
import com.islamsenegal.ui.components.common.TopicGridItem
import com.islamsenegal.ui.components.common.fatawaTagIcon
import com.islamsenegal.ui.screens.writtenfatawa.WrittenFatawaHomeContent
import com.islamsenegal.ui.util.localizedNumber
import org.jetbrains.compose.resources.pluralStringResource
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
    val categories = uiState.categories

    RefreshContent(
        isRefreshing = categories != null && uiState.isLoading,
        error = uiState.error?.takeIf { categories != null },
        onRefresh = viewModel::loadCategories,
        onRetry = viewModel::loadCategories,
        modifier = modifier,
    ) {
        when {
            categories == null && uiState.error != null -> ErrorView(error = uiState.error, onRetry = viewModel::loadCategories)
            categories == null -> FatawaTopicGrid { items(6, key = { "shimmer-$it" }) { ShimmerTopicGridItem() } }
            categories.isEmpty() ->
                ErrorView(message = Res.string.fatawa_empty, icon = Icons.Outlined.Forum, onRetry = viewModel::loadCategories)
            else ->
                FatawaTopicGrid {
                    items(categories, key = { it.id ?: 0 }) { category ->
                        TopicGridItem(
                            title = category.title ?: category.name ?: "",
                            icon = fatawaTagIcon(category.id),
                            countLabel =
                                category.trackCount?.let {
                                    pluralStringResource(
                                        Res.plurals.tracks_count,
                                        it,
                                        localizedNumber(it),
                                    )
                                },
                            onClick = { onItemClick((category.id ?: 0) to (category.name ?: category.title ?: "")) },
                            selected = selectedId?.let { category.id == it },
                        )
                    }
                }
        }
    }
}

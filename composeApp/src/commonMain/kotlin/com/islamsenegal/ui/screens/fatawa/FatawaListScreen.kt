package com.islamsenegal.ui.screens.fatawa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.tab_fatawa
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.RefreshContent
import com.islamsenegal.ui.components.common.TopicGridItem
import com.islamsenegal.ui.components.common.fatawaTagIcon
import com.islamsenegal.ui.components.shimmer.ShimmerGridItem
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FatawaListScreen(
    onCategoryClick: (tagId: Int, categoryName: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FatawaListViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize()) {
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
                                onClick = {
                                    onCategoryClick(
                                        category.id ?: 0,
                                        category.name ?: category.title ?: "",
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

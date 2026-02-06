package com.islamsenegal.ui.screens.fatawa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.PlaylistGridItem
import com.islamsenegal.ui.components.shimmer.ShimmerGridItem
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FatawaListScreen(
    onCategoryClick: (tagId: Int, categoryName: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FatawaListViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    when {
        uiState.isLoading -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = modifier.fillMaxSize()
            ) {
                items(6) { ShimmerGridItem() }
            }
        }

        uiState.error != null -> {
            ErrorView(
                message = uiState.error,
                onRetry = { viewModel.loadCategories() },
                modifier = modifier
            )
        }

        else -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = modifier.fillMaxSize()
            ) {
                items(
                    items = uiState.categories,
                    key = { it.id ?: 0 }
                ) { category ->
                    PlaylistGridItem(
                        playlist = category,
                        onClick = {
                            onCategoryClick(
                                category.id ?: 0,
                                category.name ?: category.title ?: ""
                            )
                        }
                    )
                }
            }
        }
    }
}

package com.islamsenegal.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import app.cash.paging.compose.collectAsLazyPagingItems
import app.cash.paging.compose.itemKey
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.collection_clear_search
import com.islamsenegal.shared.collection_empty
import com.islamsenegal.shared.collection_label
import com.islamsenegal.shared.collection_search_hint
import com.islamsenegal.shared.retry_text
import com.islamsenegal.shared.search_no_results
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.shimmer.ShimmerGridItem
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun CollectionLibraryScreen(
    onBack: () -> Unit,
    onCollectionClick: (Int) -> Unit,
    viewModel: CollectionLibraryViewModel = koinViewModel(),
) {
    val query by viewModel.query.collectAsState()
    val collections = viewModel.collections.collectAsLazyPagingItems()
    val refresh = collections.loadState.refresh

    Scaffold(
        topBar = { CollectionTopBar(stringResource(Res.string.collection_label), onBack) },
        containerColor = Color.Transparent,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .background(appBackgroundGradient())
                .padding(padding)
                .imePadding(),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text(stringResource(Res.string.collection_search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateQuery("") }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(Res.string.collection_clear_search),
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    refresh is LoadState.Error ->
                        ErrorView(error = refresh.error, onRetry = collections::retry)

                    refresh is LoadState.NotLoading && collections.itemCount == 0 ->
                        if (query.isBlank()) {
                            ErrorView(message = Res.string.collection_empty, icon = Icons.Outlined.LibraryMusic)
                        } else {
                            ErrorView(message = Res.string.search_no_results, icon = Icons.Outlined.SearchOff)
                        }

                    else ->
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(150.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding =
                                PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 12.dp,
                                ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (refresh is LoadState.Loading) {
                                items(6) { ShimmerGridItem() }
                            }

                            items(
                                if (refresh is LoadState.Loading) 0 else collections.itemCount,
                                key = collections.itemKey { it.id },
                            ) { index ->
                                collections[index]?.let { collection ->
                                    CollectionCard(collection, onClick = { onCollectionClick(collection.id) })
                                }
                            }

                            if (collections.loadState.append is LoadState.Loading) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }

                            if (collections.loadState.append is LoadState.Error) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    TextButton(onClick = collections::retry) {
                                        Text(stringResource(Res.string.retry_text))
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
}

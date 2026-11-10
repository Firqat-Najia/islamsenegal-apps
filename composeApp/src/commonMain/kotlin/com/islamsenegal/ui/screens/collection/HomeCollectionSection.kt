package com.islamsenegal.ui.screens.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.cachedIn
import app.cash.paging.compose.LazyPagingItems
import app.cash.paging.compose.itemKey
import com.islamsenegal.data.models.PlaylistSummary
import com.islamsenegal.data.repository.PlaylistRepository
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.collection_label
import com.islamsenegal.shared.collection_view_all
import com.islamsenegal.shared.retry_text
import com.islamsenegal.ui.components.shimmer.ShimmerGridItem
import org.jetbrains.compose.resources.stringResource

class HomeCollectionsViewModel(
    repository: PlaylistRepository,
) : ViewModel() {
    val promotions = repository.getPromotedPlaylists().cachedIn(viewModelScope)
}

@Composable
internal fun HomeCollectionSection(
    promotions: LazyPagingItems<PlaylistSummary>,
    onLibraryClick: () -> Unit,
    onCollectionClick: (Int) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.collection_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onLibraryClick) {
                Text(stringResource(Res.string.collection_view_all))
            }
        }
        if (promotions.loadState.refresh is LoadState.Loading && promotions.itemCount == 0) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = false,
            ) {
                items(2) { ShimmerGridItem(Modifier.width(176.dp).height(196.dp)) }
            }
        } else if (promotions.itemCount > 0) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(promotions.itemCount, key = promotions.itemKey { it.id }) { index ->
                    promotions[index]?.let { collection ->
                        CollectionCard(
                            collection = collection,
                            onClick = { onCollectionClick(collection.id) },
                            modifier = Modifier.width(176.dp),
                        )
                    }
                }

                if (promotions.loadState.append is LoadState.Error) {
                    item {
                        TextButton(onClick = promotions::retry) {
                            Text(stringResource(Res.string.retry_text))
                        }
                    }
                }
            }
        }
    }
}

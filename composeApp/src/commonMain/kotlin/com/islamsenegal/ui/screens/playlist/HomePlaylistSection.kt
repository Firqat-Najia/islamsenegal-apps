package com.islamsenegal.ui.screens.playlist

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
import com.islamsenegal.data.models.PlaylistSummary
import com.islamsenegal.data.repository.PlaylistRepository
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.playlist_label
import com.islamsenegal.shared.playlist_view_all
import com.islamsenegal.shared.retry_text
import com.islamsenegal.ui.components.shimmer.ShimmerGridItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import org.jetbrains.compose.resources.stringResource

class HomePlaylistsViewModel(
    repository: PlaylistRepository,
) : ViewModel() {
    private val saved = MutableStateFlow<List<PlaylistSummary>>(emptyList())
    val savedPromotions = saved.asStateFlow()
    val promotions =
        repository
            .getPromotedPlaylists()
            .onStart { saved.value = repository.savedPromotions() }
            .cachedIn(viewModelScope)
}

@Composable
internal fun HomePlaylistSection(
    promotions: LazyPagingItems<PlaylistSummary>,
    saved: List<PlaylistSummary>,
    onLibraryClick: () -> Unit,
    onPlaylistClick: (Int) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.playlist_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onLibraryClick) {
                Text(stringResource(Res.string.playlist_view_all))
            }
        }
        val fallback = saved.takeIf { promotions.itemCount == 0 && promotions.loadState.refresh !is LoadState.NotLoading }
        val count = fallback?.size ?: promotions.itemCount
        if (promotions.loadState.refresh is LoadState.Loading && count == 0) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = false,
            ) {
                items(2) { ShimmerGridItem(Modifier.width(176.dp).height(196.dp)) }
            }
        } else if (count > 0) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(count, key = { index -> fallback?.get(index)?.id ?: promotions.peek(index)?.id ?: index }) { index ->
                    (fallback?.get(index) ?: promotions[index])?.let { playlist ->
                        PlaylistCard(
                            playlist = playlist,
                            onClick = { onPlaylistClick(playlist.id) },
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

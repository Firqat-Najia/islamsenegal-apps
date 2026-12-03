package com.islamsenegal.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.islamsenegal.data.models.PaginatedResponse
import com.islamsenegal.data.models.PlaylistSummary
import com.islamsenegal.desktop.resources.desktop_continue
import com.islamsenegal.desktop.resources.desktop_load_more
import com.islamsenegal.desktop.resources.desktop_loading
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.playlist_clear_search
import com.islamsenegal.shared.playlist_empty
import com.islamsenegal.shared.playlist_search_hint
import com.islamsenegal.shared.retry_text
import com.islamsenegal.shared.search
import com.islamsenegal.shared.search_no_results
import com.islamsenegal.shared.tracks_count
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.islamsenegal.desktop.resources.Res as DesktopRes

internal class DesktopCataloguePages<T>(
    private val itemId: (T) -> Int?,
) {
    var query by mutableStateOf("")
        private set
    var items by mutableStateOf(emptyList<T>())
        private set
    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<Exception?>(null)
        private set
    var hasMore by mutableStateOf(false)
        private set
    private var request by mutableStateOf(BrowseRequest())
    private var loadedQuery = ""

    fun search(value: String) {
        query = value
        val term = value.trim()
        if (term == request.query) return
        items = emptyList()
        error = null
        hasMore = false
        loading = true
        request = BrowseRequest(query = term, attempt = request.attempt + 1)
    }

    fun loadMore() {
        if (!loading && hasMore && error == null) {
            loading = true
            request = request.copy(page = request.page + 1)
        }
    }

    fun retry() {
        if (!loading && error != null) {
            loading = true
            error = null
            request = request.copy(attempt = request.attempt + 1)
        }
    }

    @Composable
    fun Load(
        onQueryChanged: suspend () -> Unit,
        fetchPage: suspend (Int, String) -> PaginatedResponse<T>,
    ) {
        val requested = request
        LaunchedEffect(requested) {
            if (loadedQuery != requested.query) {
                onQueryChanged()
                delay(280)
            }
            try {
                val page = catalogueRequest { fetchPage(requested.page, requested.query) }
                if (requested != request) return@LaunchedEffect
                loadedQuery = requested.query
                val prior = if (requested.page == 1) emptyList() else items
                items = (prior + page.items).distinctBy(itemId)
                hasMore = page.hasNextPage
            } catch (failure: Exception) {
                if (failure is kotlinx.coroutines.CancellationException) throw failure
                if (requested != request) return@LaunchedEffect
                error = failure
            }
            loading = false
        }
    }
}

private data class BrowseRequest(
    val query: String = "",
    val page: Int = 1,
    val attempt: Int = 0,
)

@Composable
internal fun DesktopCatalogue(
    section: DesktopSection,
    catalogue: DesktopCataloguePages<PlaylistSummary>,
    reciterFilter: String,
    onReciterFilterChange: (String) -> Unit,
    gridState: LazyGridState,
    searchFocus: FocusRequester,
    checkpoint: ResumeCheckpoint?,
    resuming: Boolean,
    resumeError: String?,
    onResume: (ResumeCheckpoint) -> Unit,
    onOpenPlaylist: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val browsing = section == DesktopSection.Browse
    val activeFilter = if (browsing) catalogue.query else reciterFilter
    val visibleItems =
        remember(browsing, catalogue.items, reciterFilter) {
            if (browsing || reciterFilter.isBlank()) {
                catalogue.items
            } else {
                catalogue.items.filter { it.title.matchesFilter(reciterFilter) }
            }
        }
    if (!browsing) {
        LaunchedEffect(reciterFilter, catalogue.items.size, catalogue.hasMore, catalogue.loading, catalogue.error) {
            if (reciterFilter.isNotBlank() && catalogue.hasMore && !catalogue.loading && catalogue.error == null) {
                catalogue.loadMore()
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        DesktopCatalogueHeader(
            title = stringResource(section.label),
            query = activeFilter,
            onQueryChange = if (browsing) catalogue::search else onReciterFilterChange,
            searchHint = stringResource(if (browsing) Res.string.playlist_search_hint else Res.string.search),
            searchModifier = if (browsing) Modifier.focusRequester(searchFocus) else Modifier,
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(166.dp),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (activeFilter.isBlank() && (checkpoint != null || resumeError != null)) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (checkpoint != null) {
                                ContinueListening(checkpoint, resuming) { onResume(checkpoint) }
                            }
                            if (resumeError != null) {
                                Text(
                                    resumeError,
                                    color = colors.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                )
                            }
                        }
                    }
                }
                items(visibleItems, key = { it.id }) { playlist ->
                    PlaylistTile(playlist, showZeroCount = browsing) { onOpenPlaylist(playlist.id) }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    when {
                        catalogue.loading -> DesktopLoading()
                        catalogue.error != null -> CatalogueError(requireNotNull(catalogue.error), catalogue::retry)
                        visibleItems.isEmpty() ->
                            Text(
                                text =
                                    stringResource(
                                        if (activeFilter.isBlank()) Res.string.playlist_empty else Res.string.search_no_results,
                                    ),
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        catalogue.hasMore ->
                            TextButton(
                                onClick = catalogue::loadMore,
                            ) { Text(stringResource(DesktopRes.string.desktop_load_more)) }
                    }
                }
            }
            if (visibleItems.isNotEmpty()) {
                VerticalScrollbar(
                    adapter = rememberScrollbarAdapter(gridState),
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(bottom = 8.dp),
                )
            }
        }
    }
}

@Composable
internal fun DesktopCatalogueHeader(
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    searchHint: String,
    searchModifier: Modifier = Modifier,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        DesktopSearchField(
            value = query,
            onValueChange = { onQueryChange(it.take(160)) },
            placeholder = searchHint,
            modifier = searchModifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun DesktopSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val focusTracker = LocalTextInputFocus.current
    var focused by remember { mutableStateOf(false) }
    DisposableEffect(focused) {
        if (focused) {
            focusTracker.acquire()
            onDispose { focusTracker.release() }
        } else {
            onDispose { }
        }
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.onFocusChanged { focused = it.hasFocus },
        placeholder = {
            Text(
                placeholder,
                color = colors.onSurfaceVariant,
            )
        },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.onSurfaceVariant) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                val clearLabel = stringResource(Res.string.playlist_clear_search)
                DesktopTooltip(clearLabel) {
                    IconButton(onClick = { onValueChange("") }, modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)) {
                        Icon(Icons.Default.Close, contentDescription = clearLabel)
                    }
                }
            }
        },
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                unfocusedBorderColor = extended.cardBorder,
                focusedBorderColor = colors.primary,
            ),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
private fun PlaylistTile(
    playlist: PlaylistSummary,
    showZeroCount: Boolean,
    onOpen: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val shape = RoundedCornerShape(14.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val borderColor =
        when {
            focused -> colors.primary
            hovered -> colors.primary.copy(alpha = 0.5f)
            else -> extended.cardBorder
        }
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .hoverable(interactionSource)
                .pointerHoverIcon(PointerIcon.Hand)
                .onFocusChanged { focused = it.isFocused }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onOpen,
                ),
        color = if (hovered) extended.hoverSurface else colors.surface,
        shape = shape,
        border = BorderStroke(if (focused) 2.dp else 1.dp, borderColor),
    ) {
        Column(Modifier.padding(10.dp)) {
            Artwork(playlist.coverUrl, Modifier.fillMaxWidth().aspectRatio(1.55f), Alignment.TopCenter)
            Text(
                text = playlist.title,
                modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 8.dp),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val count =
                playlist.trackCount.takeIf { it > 0 || showZeroCount }?.let {
                    pluralStringResource(Res.plurals.tracks_count, it, localizedDigits(it.toString()))
                }
            val duration = playlist.durationMs?.takeIf { it > 0 }?.let { localizedDuration(it) }
            Text(
                text = listOfNotNull(count, duration).joinToString(" · "),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ContinueListening(
    checkpoint: ResumeCheckpoint,
    resuming: Boolean,
    onResume: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val borderColor =
        when {
            focused -> colors.primary
            hovered -> colors.primary.copy(alpha = 0.6f)
            else -> colors.primary.copy(alpha = 0.28f)
        }
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .hoverable(interactionSource)
                .pointerHoverIcon(PointerIcon.Hand)
                .onFocusChanged { focused = it.isFocused }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    enabled = !resuming,
                    onClick = onResume,
                ),
        shape = shape,
        color = colors.surfaceVariant,
        border = BorderStroke(if (focused) 2.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(DesktopRes.string.desktop_continue),
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
                Text(
                    text = checkpoint.title,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (resuming) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    text = localizedDuration(checkpoint.positionMs),
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                            color = colors.onSurfaceVariant,
                        ),
                )
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun DesktopLoading() {
    Row(
        modifier = Modifier.padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        Text(stringResource(DesktopRes.string.desktop_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun CatalogueError(
    error: Throwable,
    onRetry: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, desktopColors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                catalogueErrorMessage(error),
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onRetry, modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)) {
                Text(stringResource(Res.string.retry_text))
            }
        }
    }
}

package com.islamsenegal.ui.screens.writtenfatawa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.cachedIn
import app.cash.paging.compose.LazyPagingItems
import app.cash.paging.compose.collectAsLazyPagingItems
import com.islamsenegal.data.models.WrittenFatwaSummary
import com.islamsenegal.data.models.WrittenFatwaThemeDetail
import com.islamsenegal.data.repository.WrittenFatwaRepository
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.back
import com.islamsenegal.shared.retry_text
import com.islamsenegal.shared.written_all
import com.islamsenegal.shared.written_questions_count
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem
import com.islamsenegal.ui.util.errorMessageRes
import com.islamsenegal.ui.util.localizedNumber
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

data class WrittenFatwaThemeUiState(
    val detail: WrittenFatwaThemeDetail? = null,
    val isLoading: Boolean = false,
    val error: Throwable? = null,
)

/**
 * A theme opened from the grid, a badge or a link. [rootSlug] comes from the
 * navigation argument and is what "Toutes" always shows: the theme's own
 * questions and its sub-themes'.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WrittenFatwaThemeViewModel(
    val rootSlug: String,
    private val repository: WrittenFatwaRepository,
) : ViewModel() {
    private val state = MutableStateFlow(WrittenFatwaThemeUiState())
    val uiState: StateFlow<WrittenFatwaThemeUiState> = state.asStateFlow()

    private val selected = MutableStateFlow(rootSlug)
    val selectedSlug: StateFlow<String> = selected.asStateFlow()

    // Only the list reloads when a chip changes; the header and chips come from uiState.
    val questions: Flow<PagingData<WrittenFatwaSummary>> =
        selected.flatMapLatest(repository::themeQuestions).cachedIn(viewModelScope)

    init {
        load()
    }

    fun select(slug: String) {
        selected.value = slug
    }

    fun load() {
        if (state.value.isLoading) return
        state.value = state.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            state.value =
                try {
                    WrittenFatwaThemeUiState(detail = repository.getTheme(rootSlug))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    state.value.copy(isLoading = false, error = e)
                }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrittenFatwaThemeScreen(
    viewModel: WrittenFatwaThemeViewModel,
    onBack: () -> Unit,
    onFatwaClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val detail = uiState.detail
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = detail?.theme?.name.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                navigationIcon = { BackButton(onBack) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier,
    ) { padding ->
        Box(Modifier.fillMaxSize().background(brush = appBackgroundGradient()).padding(padding)) {
            when {
                detail != null -> ThemeQuestions(viewModel, detail, onFatwaClick)
                uiState.error != null -> ErrorView(error = uiState.error, onRetry = viewModel::load)
                else -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeQuestions(
    viewModel: WrittenFatwaThemeViewModel,
    detail: WrittenFatwaThemeDetail,
    onFatwaClick: (Int) -> Unit,
) {
    val questions = viewModel.questions.collectAsLazyPagingItems()
    val selectedSlug by viewModel.selectedSlug.collectAsState()
    val showingAll = selectedSlug == viewModel.rootSlug
    LazyColumn(
        modifier = Modifier.fillMaxSize().contentWidth(),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item(key = "count") {
            Text(
                text =
                    pluralStringResource(
                        Res.plurals.written_questions_count,
                        detail.theme.questionsCount,
                        localizedNumber(detail.theme.questionsCount),
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.extendedColors.textSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        if (detail.childThemes.isNotEmpty()) {
            item(key = "chips") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    FilterChip(
                        selected = showingAll,
                        onClick = { viewModel.select(viewModel.rootSlug) },
                        label = { Text(stringResource(Res.string.written_all)) },
                    )
                    detail.childThemes.forEach { child ->
                        FilterChip(
                            selected = selectedSlug == child.slug,
                            onClick = { viewModel.select(child.slug) },
                            label = { Text(child.name) },
                        )
                    }
                }
            }
        }
        pagedFatawa(questions, onFatwaClick, showTheme = showingAll && detail.childThemes.isNotEmpty())
    }
}

/** A paged list of written fatawa with its loading, error and retry rows; keys are namespaced by "fatwa-". */
internal fun LazyListScope.pagedFatawa(
    items: LazyPagingItems<WrittenFatwaSummary>,
    onFatwaClick: (Int) -> Unit,
    showTheme: Boolean = true,
) {
    val refresh = items.loadState.refresh
    when {
        refresh is LoadState.Loading && items.itemCount == 0 -> items(6, key = { "fatwa-shimmer-$it" }) { ShimmerTrackItem() }
        refresh is LoadState.Error && items.itemCount == 0 -> item(key = "fatwa-refresh-error") { RetryRow(refresh.error, items::retry) }
        else -> {
            items(count = items.itemCount, key = { index ->
                items.peek(index)?.let { "fatwa-${it.id}" } ?: "fatwa-index-$index"
            }) { index ->
                items[index]?.let { WrittenFatwaListItem(it, onClick = { onFatwaClick(it.id) }, showTheme = showTheme) }
            }
            when (val append = items.loadState.append) {
                is LoadState.Loading -> item(key = "fatwa-append-loading") { ShimmerTrackItem() }
                is LoadState.Error -> item(key = "fatwa-append-error") { RetryRow(append.error, items::retry) }
                else -> Unit
            }
        }
    }
}

@Composable
private fun RetryRow(
    error: Throwable,
    onRetry: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(errorMessageRes(error)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry) { Text(stringResource(Res.string.retry_text)) }
    }
}

@Composable
internal fun BackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(Res.string.back),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

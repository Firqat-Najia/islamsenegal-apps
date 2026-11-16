package com.islamsenegal.ui.screens.writtenfatawa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamsenegal.data.models.WrittenFatawaHome
import com.islamsenegal.data.models.WrittenFatwaThemeCard
import com.islamsenegal.data.repository.WrittenFatwaRepository
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.written_empty
import com.islamsenegal.shared.written_questions_count
import com.islamsenegal.shared.written_recent
import com.islamsenegal.shared.written_subtitle
import com.islamsenegal.shared.written_themes
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.RefreshContent
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.components.shimmer.ShimmerGridItem
import com.islamsenegal.ui.util.localizedNumber
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

data class WrittenFatawaHomeUiState(
    val home: WrittenFatawaHome? = null,
    val isLoading: Boolean = false,
    val error: Throwable? = null,
)

class WrittenFatawaHomeViewModel(
    private val repository: WrittenFatwaRepository,
) : ViewModel() {
    private val state = MutableStateFlow(WrittenFatawaHomeUiState())
    val uiState: StateFlow<WrittenFatawaHomeUiState> = state.asStateFlow()

    init {
        load()
    }

    fun load() {
        if (state.value.isLoading) return
        state.value = state.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            state.value =
                try {
                    WrittenFatawaHomeUiState(home = repository.getHome())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    state.value.copy(isLoading = false, error = e)
                }
        }
    }
}

/** The Écrites side of the Fatawa tab: themes, then the newest questions. */
@Composable
fun WrittenFatawaHomeContent(
    onThemeClick: (slug: String) -> Unit,
    onFatwaClick: (id: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WrittenFatawaHomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val home = uiState.home
    RefreshContent(
        isRefreshing = home != null && uiState.isLoading,
        error = uiState.error?.takeIf { home != null },
        onRefresh = viewModel::load,
        onRetry = viewModel::load,
        modifier = modifier,
    ) {
        when {
            home == null && uiState.error != null -> ErrorView(error = uiState.error, onRetry = viewModel::load)
            home == null -> ThemeGrid { items(6, key = { "shimmer-$it" }) { ShimmerGridItem() } }
            home.themes.isEmpty() && home.recentQuestions.isEmpty() ->
                ErrorView(message = Res.string.written_empty, icon = Icons.Outlined.Description)
            else ->
                ThemeGrid {
                    fullWidth("subtitle") {
                        Text(
                            text = stringResource(Res.string.written_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppTheme.extendedColors.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                    if (home.themes.isNotEmpty()) fullWidth("themes-title") { SectionTitle(stringResource(Res.string.written_themes)) }
                    items(home.themes, key = { "theme-${it.slug}" }) { theme ->
                        WrittenFatwaThemeTile(theme, onClick = { onThemeClick(theme.slug) })
                    }
                    if (home.recentQuestions.isNotEmpty()) {
                        fullWidth(
                            "recent-title",
                        ) { SectionTitle(stringResource(Res.string.written_recent)) }
                    }
                    items(home.recentQuestions, key = { "recent-${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { fatwa ->
                        WrittenFatwaListItem(fatwa, onClick = { onFatwaClick(fatwa.id) })
                    }
                }
        }
    }
}

@Composable
private fun ThemeGrid(content: androidx.compose.foundation.lazy.grid.LazyGridScope.() -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(140.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().contentWidth(),
        content = content,
    )
}

private fun androidx.compose.foundation.lazy.grid.LazyGridScope.fullWidth(
    key: String,
    content: @Composable () -> Unit,
) = item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
internal fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
    )
}

/** A theme card: icon, name and question count, no chevron. */
@Composable
private fun WrittenFatwaThemeTile(
    theme: WrittenFatwaThemeCard,
    onClick: () -> Unit,
) {
    val extended = AppTheme.extendedColors
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 140.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(extended.cardBackground)
                .clickable(onClick = onClick)
                .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(extended.tealMuted), contentAlignment = Alignment.Center) {
            WrittenFatwaThemeIcon(theme)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = theme.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = pluralStringResource(Res.plurals.written_questions_count, theme.questionsCount, localizedNumber(theme.questionsCount)),
            style = MaterialTheme.typography.labelSmall,
            color = extended.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

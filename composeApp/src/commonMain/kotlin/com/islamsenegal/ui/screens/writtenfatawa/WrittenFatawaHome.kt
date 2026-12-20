package com.islamsenegal.ui.screens.writtenfatawa

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamsenegal.data.models.WrittenFatawaHome
import com.islamsenegal.data.repository.WrittenFatwaRepository
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.written_empty
import com.islamsenegal.shared.written_questions_count
import com.islamsenegal.shared.written_recent
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.RefreshContent
import com.islamsenegal.ui.components.common.ShimmerTopicGridItem
import com.islamsenegal.ui.components.common.TopicGridItem
import com.islamsenegal.ui.components.common.writtenFatwaThemeIcon
import com.islamsenegal.ui.screens.fatawa.FatawaTopicGrid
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
            home == null -> FatawaTopicGrid { items(6, key = { "shimmer-$it" }) { ShimmerTopicGridItem() } }
            home.themes.isEmpty() && home.recentQuestions.isEmpty() ->
                ErrorView(message = Res.string.written_empty, icon = Icons.Outlined.Description, onRetry = viewModel::load)
            else ->
                FatawaTopicGrid(showThemesHeading = home.themes.isNotEmpty()) {
                    items(home.themes, key = { "theme-${it.slug}" }) { theme ->
                        TopicGridItem(
                            title = theme.name,
                            icon = writtenFatwaThemeIcon(theme),
                            countLabel =
                                pluralStringResource(
                                    Res.plurals.written_questions_count,
                                    theme.questionsCount,
                                    localizedNumber(theme.questionsCount),
                                ),
                            onClick = { onThemeClick(theme.slug) },
                        )
                    }
                    if (home.recentQuestions.isNotEmpty()) {
                        item(key = "recent-title", span = { GridItemSpan(maxLineSpan) }) {
                            SectionTitle(stringResource(Res.string.written_recent))
                        }
                    }
                    items(home.recentQuestions, key = { "recent-${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { fatwa ->
                        WrittenFatwaListItem(fatwa, onClick = { onFatwaClick(fatwa.id) })
                    }
                }
        }
    }
}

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

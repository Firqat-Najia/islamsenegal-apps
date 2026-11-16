package com.islamsenegal.ui.screens.writtenfatawa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.islamsenegal.data.models.WrittenFatwa
import com.islamsenegal.data.repository.WrittenFatwaFavoriteRepository
import com.islamsenegal.data.repository.WrittenFatwaRepository
import com.islamsenegal.links.AppLinks
import com.islamsenegal.links.LinkTarget
import com.islamsenegal.platform.ShareHandler
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.add_to_favorites
import com.islamsenegal.shared.remove_from_favorites
import com.islamsenegal.shared.share
import com.islamsenegal.shared.written_answer
import com.islamsenegal.shared.written_question
import com.islamsenegal.shared.written_read_also
import com.islamsenegal.shared.written_reference
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.LocalRatingController
import com.islamsenegal.ui.components.common.contentWidth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

data class WrittenFatwaUiState(
    val fatwa: WrittenFatwa? = null,
    val error: Throwable? = null,
)

/**
 * A favourite opens from its saved copy at once; the network copy then
 * replaces it and refreshes what is saved. Without network, or once the
 * question is withdrawn online, the saved copy stays readable.
 */
class WrittenFatwaViewModel(
    private val id: Int,
    private val repository: WrittenFatwaRepository,
    private val favorites: WrittenFatwaFavoriteRepository,
) : ViewModel() {
    private val state = MutableStateFlow(WrittenFatwaUiState())
    val uiState: StateFlow<WrittenFatwaUiState> = state.asStateFlow()

    val isFavorite: StateFlow<Boolean> = favorites.isFavorite(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        load()
    }

    fun load() {
        state.value = state.value.copy(error = null)
        viewModelScope.launch {
            if (state.value.fatwa == null) favorites.saved(id)?.let { state.value = WrittenFatwaUiState(fatwa = it) }
            try {
                val fresh = repository.getFatwa(id)
                state.value = WrittenFatwaUiState(fatwa = fresh)
                favorites.refresh(fresh)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (state.value.fatwa == null) state.value = WrittenFatwaUiState(error = e)
            }
        }
    }

    /** Returns true when the fatwa became a favourite. */
    fun toggleFavorite(): Boolean {
        val fatwa = state.value.fatwa ?: return false
        val adding = !isFavorite.value
        viewModelScope.launch { favorites.toggle(fatwa) }
        return adding
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrittenFatwaScreen(
    viewModel: WrittenFatwaViewModel,
    onBack: () -> Unit,
    onThemeClick: (slug: String) -> Unit,
    onFatwaClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    shareHandler: ShareHandler = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val isFavorite by viewModel.isFavorite.collectAsState()
    val ratingController = LocalRatingController.current
    val fatwa = uiState.fatwa
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = { BackButton(onBack) },
                actions = {
                    if (fatwa != null) {
                        IconButton(onClick = { if (viewModel.toggleFavorite()) ratingController.onFavoriteAdded() }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription =
                                    stringResource(
                                        if (isFavorite) Res.string.remove_from_favorites else Res.string.add_to_favorites,
                                    ),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = {
                            shareHandler.share(fatwa.title, "${fatwa.title}\n${AppLinks.url(LinkTarget.WrittenFatwa(fatwa.id))}")
                        }) {
                            Icon(
                                Icons.Filled.Share,
                                contentDescription = stringResource(Res.string.share),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier,
    ) { padding ->
        Box(Modifier.fillMaxSize().background(brush = appBackgroundGradient()).padding(padding)) {
            when {
                fatwa != null -> FatwaReading(fatwa, onThemeClick, onFatwaClick)
                uiState.error != null -> ErrorView(error = uiState.error, onRetry = viewModel::load)
                else -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun FatwaReading(
    fatwa: WrittenFatwa,
    onThemeClick: (String) -> Unit,
    onFatwaClick: (Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().contentWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "theme") {
            AssistChip(
                onClick = { onThemeClick(fatwa.theme.slug) },
                label = { Text(fatwa.theme.name) },
                colors = AssistChipDefaults.assistChipColors(labelColor = MaterialTheme.colorScheme.primary),
            )
        }
        item(key = "title") {
            InContentDirection(fatwa.title) {
                Text(
                    text = fatwa.title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = contentAlign(fatwa.title),
                    modifier = Modifier.fillMaxWidth(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        item(key = "question") {
            Section(stringResource(Res.string.written_question)) {
                InContentDirection(fatwa.question) {
                    Text(
                        text = fatwa.question,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                        textAlign = contentAlign(fatwa.question),
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        item(key = "answer") { Section(stringResource(Res.string.written_answer)) { AnswerBlocks(fatwa.answer) } }
        fatwa.reference?.takeIf { it.isNotBlank() }?.let { reference ->
            item(key = "reference") { Section(stringResource(Res.string.written_reference)) { AnswerBlocks(reference) } }
        }
        if (fatwa.related.isNotEmpty()) {
            item(key = "related-title") { SectionTitle(stringResource(Res.string.written_read_also), Modifier.padding(top = 8.dp)) }
            items(fatwa.related, key = { "related-${it.id}" }) { related ->
                WrittenFatwaListItem(related, onClick = { onFatwaClick(related.id) }, showTheme = false)
            }
        }
    }
}

@Composable
private fun Section(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AppTheme.extendedColors.cardBackground)
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}

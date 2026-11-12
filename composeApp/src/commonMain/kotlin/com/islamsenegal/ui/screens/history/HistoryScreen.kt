package com.islamsenegal.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.back
import com.islamsenegal.shared.history_cancel
import com.islamsenegal.shared.history_clear
import com.islamsenegal.shared.history_clear_confirmation
import com.islamsenegal.shared.history_empty
import com.islamsenegal.shared.history_menu
import com.islamsenegal.shared.history_remove
import com.islamsenegal.shared.recently_listened
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.screens.favorites.FavoriteSectionTitle
import com.islamsenegal.ui.util.formatHistoryDate
import com.islamsenegal.ui.util.localizedDigits
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val entries by viewModel.entries.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val removeLabel = stringResource(Res.string.history_remove)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.recently_listened)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.back))
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, stringResource(Res.string.history_menu))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.history_clear)) },
                                enabled = entries.isNotEmpty(),
                                onClick = {
                                    menuOpen = false
                                    confirmClear = true
                                },
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { HistorySnackbar(viewModel) },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(appBackgroundGradient()).padding(padding)) {
            if (entries.isEmpty()) {
                ErrorView(message = Res.string.history_empty, icon = Icons.Outlined.Headphones)
            } else {
                val zone = TimeZone.currentSystemDefault()
                LazyColumn(Modifier.fillMaxSize().contentWidth()) {
                    entries.groupBy { Instant.fromEpochMilliseconds(it.listenedAt).toLocalDateTime(zone).date }.forEach { (date, rows) ->
                        item(key = "date-$date") {
                            val locale = Locale.current
                            val languageTag = if (locale.language in setOf("fr", "en", "ar", "es")) locale.toLanguageTag() else "fr"
                            FavoriteSectionTitle(localizedDigits(formatHistoryDate(rows.first().listenedAt, languageTag)))
                        }
                        items(rows, key = { it.trackId }) { entry ->
                            val dismiss = rememberSwipeToDismissBoxState()
                            if (dismiss.currentValue == SwipeToDismissBoxValue.EndToStart) {
                                LaunchedEffect(entry.trackId) { viewModel.remove(entry.trackId.toInt()) }
                            }
                            SwipeToDismissBox(
                                state = dismiss,
                                enableDismissFromStartToEnd = false,
                                backgroundContent = {
                                    Box(
                                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(16.dp),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        Icon(Icons.Filled.Delete, removeLabel, tint = MaterialTheme.colorScheme.onErrorContainer)
                                    }
                                },
                            ) {
                                HistoryRow(
                                    entry,
                                    onPlay = { viewModel.play(entry.trackId.toInt()) },
                                    modifier =
                                        Modifier.background(MaterialTheme.colorScheme.surface).semantics {
                                            customActions =
                                                listOf(
                                                    CustomAccessibilityAction(removeLabel) {
                                                        viewModel.remove(entry.trackId.toInt())
                                                        true
                                                    },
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
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(Res.string.history_clear)) },
            text = { Text(stringResource(Res.string.history_clear_confirmation)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clear()
                    confirmClear = false
                }) { Text(stringResource(Res.string.history_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(Res.string.history_cancel)) }
            },
        )
    }
}

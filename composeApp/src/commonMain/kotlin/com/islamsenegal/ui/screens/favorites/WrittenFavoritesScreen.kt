package com.islamsenegal.ui.screens.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.back
import com.islamsenegal.shared.remove_from_favorites
import com.islamsenegal.shared.written_favorites
import com.islamsenegal.shared.written_favorites_empty
import com.islamsenegal.shared.written_favorites_hint
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.screens.writtenfatawa.WrittenFatwaListItem
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Saved written fatawa, opened from the Library; removed by swipe or by the heart, as audio favourites are. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrittenFavoritesScreen(
    onBack: () -> Unit,
    onWrittenFatwaClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = koinViewModel(),
) {
    val fatawa by viewModel.writtenFatawa.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(Res.string.written_favorites),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.back),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier,
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(brush = appBackgroundGradient())
                    .padding(padding),
        ) {
            if (fatawa.isEmpty()) {
                ErrorView(
                    message = Res.string.written_favorites_empty,
                    icon = Icons.Outlined.Description,
                    hint = stringResource(Res.string.written_favorites_hint),
                )
            } else {
                LazyColumn(modifier = Modifier.contentWidth()) {
                    items(fatawa, key = { it.id }) { fatwa ->
                        val dismissState = rememberSwipeToDismissBoxState()
                        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                            LaunchedEffect(Unit) { viewModel.removeWrittenFatwa(fatwa.id) }
                        }
                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {},
                            enableDismissFromStartToEnd = false,
                            enableDismissFromEndToStart = true,
                        ) {
                            WrittenFatwaListItem(
                                fatwa = fatwa,
                                onClick = { onWrittenFatwaClick(fatwa.id) },
                                trailing = {
                                    IconButton(onClick = { viewModel.removeWrittenFatwa(fatwa.id) }) {
                                        Icon(
                                            Icons.Filled.Favorite,
                                            contentDescription = stringResource(Res.string.remove_from_favorites),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

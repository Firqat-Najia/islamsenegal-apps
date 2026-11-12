package com.islamsenegal.ui.screens.author

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cash.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import com.islamsenegal.data.models.Author
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.back
import com.islamsenegal.shared.tab_authors
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.app.appBackgroundGradient
import com.islamsenegal.ui.components.common.ErrorView
import com.islamsenegal.ui.components.common.contentWidth
import com.islamsenegal.ui.components.shimmer.ShimmerTrackItem
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorListScreen(
    onAuthorClick: (authorId: Int, authorName: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthorListViewModel = koinViewModel(),
) {
    val pagingItems = viewModel.authors.collectAsLazyPagingItems()
    val loadState = pagingItems.loadState

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.tab_authors),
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
            when {
                loadState.refresh is androidx.paging.LoadState.Loading && pagingItems.itemCount == 0 -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().contentWidth()) {
                        items(10) { ShimmerTrackItem() }
                    }
                }

                loadState.refresh is androidx.paging.LoadState.Error && pagingItems.itemCount == 0 -> {
                    val error = (loadState.refresh as androidx.paging.LoadState.Error).error
                    ErrorView(error = error, onRetry = { pagingItems.retry() })
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().contentWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        items(count = pagingItems.itemCount, key = { it }) { index ->
                            val author = pagingItems[index]
                            author?.let {
                                AuthorListItem(
                                    author = it,
                                    onClick = {
                                        onAuthorClick(
                                            it.id ?: 0,
                                            it.fullname ?: "",
                                        )
                                    },
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                )
                            }
                        }

                        if (loadState.append is androidx.paging.LoadState.Loading) {
                            items(3) { ShimmerTrackItem() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthorListItem(
    author: Author,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = author.photo,
            contentDescription = author.fullname,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = author.fullname ?: "",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val bio = author.bio
            if (!bio.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.extendedColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

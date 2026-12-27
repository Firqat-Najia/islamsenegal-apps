package com.islamsenegal.ui.components.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.LoadState
import app.cash.paging.compose.LazyPagingItems
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.error_network
import com.islamsenegal.shared.offline
import com.islamsenegal.shared.retry_text
import com.islamsenegal.ui.util.errorMessageRes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun <T : Any> RefreshContent(
    pagingItems: LazyPagingItems<T>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val refresh = pagingItems.loadState.refresh
    val hasItems = pagingItems.itemCount > 0
    RefreshContent(
        isRefreshing = hasItems && refresh is LoadState.Loading,
        error = (refresh as? LoadState.Error)?.error?.takeIf { hasItems },
        onRefresh = pagingItems::refresh,
        onRetry = pagingItems::retry,
        modifier = modifier,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RefreshContent(
    isRefreshing: Boolean,
    error: Throwable?,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier) {
        if (error != null) {
            RefreshErrorRow(error, onRetry)
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun RefreshErrorRow(
    error: Throwable,
    onRetry: () -> Unit,
) {
    val message = errorMessageRes(error)
    val offline = message == Res.string.error_network
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(if (offline) Res.string.offline else message),
            style = MaterialTheme.typography.bodyMedium,
            color = if (offline) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry) {
            Text(stringResource(Res.string.retry_text))
        }
    }
}

// Retry only while the screen is visible. Back off during long outages and stop on success.
@Composable
internal fun browsingError(
    error: Throwable?,
    refreshing: Boolean,
    onRetry: () -> Unit,
): Throwable? {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // Keep the notice and playback restrictions in place while a retry is in flight.
    var previous by remember { mutableStateOf<Throwable?>(null) }
    val visible = error ?: previous.takeIf { refreshing }
    SideEffect { previous = visible }
    val offline by rememberUpdatedState(errorMessageRes(visible) == Res.string.error_network)
    val failed by rememberUpdatedState(error != null)
    val retry by rememberUpdatedState(onRetry)
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            retryWhileOffline(snapshotFlow { offline }) { if (failed) retry() }
        }
    }
    return visible
}

internal suspend fun retryWhileOffline(
    offline: Flow<Boolean>,
    retry: () -> Unit,
) {
    offline.collectLatest { disconnected ->
        if (!disconnected) return@collectLatest
        var waitMs = 5_000L
        while (true) {
            delay(waitMs)
            retry()
            waitMs = (waitMs * 2).coerceAtMost(60_000L)
        }
    }
}

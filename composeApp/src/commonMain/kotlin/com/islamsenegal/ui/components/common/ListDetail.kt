package com.islamsenegal.ui.components.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Material's expanded width: the window fits a list and the item chosen in it side by side.
private val ListDetailMinWindowWidth = 840.dp

@Composable
private fun windowFitsListDetail(): Boolean {
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { width.toDp() } >= ListDetailMinWindowWidth
}

/**
 * A list whose items open a detail screen. On expanded windows the chosen item shows beside the list
 * ([empty] until one is chosen); otherwise, and when the window narrows with an item chosen, [onOpen]
 * opens it on its own screen. The caller keeps [selected] in saveable state.
 */
@Composable
fun <K : Any> ListDetail(
    selected: K?,
    onSelectedChange: (K?) -> Unit,
    onOpen: (K) -> Unit,
    empty: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    listWidth: Dp = 360.dp,
    list: @Composable (modifier: Modifier, onItemClick: (K) -> Unit) -> Unit,
    detail: @Composable (K) -> Unit,
) {
    val twoPane = windowFitsListDetail()
    LaunchedEffect(twoPane) {
        if (!twoPane) {
            selected?.let {
                onSelectedChange(null)
                onOpen(it)
            }
        }
    }
    if (twoPane) {
        Row(modifier) {
            list(Modifier.width(listWidth).fillMaxHeight()) { onSelectedChange(it) }
            VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                if (selected == null) empty() else key(selected) { detail(selected) }
            }
        }
    } else {
        list(modifier, onOpen)
    }
}

/** A detail pane under its title, which a detail screen shows in its top bar. */
@Composable
fun ListDetailPane(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        Box(Modifier.weight(1f)) { content() }
    }
}

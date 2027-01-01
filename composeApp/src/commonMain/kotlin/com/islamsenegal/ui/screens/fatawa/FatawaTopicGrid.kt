package com.islamsenegal.ui.screens.fatawa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.fatawa_themes
import com.islamsenegal.ui.components.common.contentWidth
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FatawaTopicGrid(
    showThemesHeading: Boolean = true,
    content: LazyGridScope.() -> Unit,
) {
    val minColumnWidth = 160.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minColumnWidth),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().contentWidth(),
    ) {
        if (showThemesHeading) {
            item(key = "themes-title", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(Res.string.fatawa_themes),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp).semantics { heading() },
                )
            }
        }
        content()
    }
}

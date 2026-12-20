package com.islamsenegal.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.islamsenegal.ui.app.AppTheme
import com.islamsenegal.ui.components.shimmer.ShimmerEffect

private val TopicTileHeight = 148.dp
private val TopicTileShape = RoundedCornerShape(16.dp)

// Category and tag tile: one outlined icon per topic instead of the backend's mixed cover images.
@Composable
fun TopicGridItem(
    title: String,
    icon: ImageVector,
    countLabel: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
) {
    val extended = AppTheme.extendedColors
    val titleStyle = MaterialTheme.typography.bodyMedium
    val titleHeight = with(LocalDensity.current) { (titleStyle.lineHeight * 2).toDp() }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TopicTileHeight)
                .clip(TopicTileShape)
                .background(extended.cardBackground)
                .then(if (selected == true) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, TopicTileShape) else Modifier)
                .then(if (selected != null) Modifier.semantics { this.selected = selected } else Modifier)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(
            modifier =
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(extended.tealMuted),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().heightIn(min = titleHeight), contentAlignment = Alignment.Center) {
            Text(
                text = title,
                style = titleStyle,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (countLabel != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelMedium,
                color = extended.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun ShimmerTopicGridItem() {
    ShimmerEffect { brush ->
        Box(
            Modifier
                .fillMaxWidth()
                .height(TopicTileHeight)
                .clip(TopicTileShape)
                .background(brush),
        )
    }
}

package com.islamsenegal.ui.screens.writtenfatawa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.islamsenegal.data.models.WrittenFatwaSummary
import com.islamsenegal.ui.app.AppTheme

/** A written fatwa in a list: the document icon always marks something to read, never to hear. */
@Composable
fun WrittenFatwaListItem(
    fatwa: WrittenFatwaSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showTheme: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val extended = AppTheme.extendedColors
    ListItem(
        headlineContent = {
            Text(
                text = fatwa.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent =
            if (showTheme) {
                {
                    Text(
                        fatwa.theme.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                null
            },
        leadingContent = {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(extended.tealMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier.clickable(onClick = onClick),
    )
}

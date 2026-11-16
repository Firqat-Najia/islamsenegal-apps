package com.islamsenegal.ui.components.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.content_audio
import com.islamsenegal.shared.content_with_count
import com.islamsenegal.shared.content_written
import com.islamsenegal.ui.util.localizedNumber
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What a list holds: something to hear, or something to read. */
enum class ContentKind(
    val label: StringResource,
    val icon: ImageVector,
) {
    Audio(Res.string.content_audio, Icons.Outlined.Headphones),
    Written(Res.string.content_written, Icons.Outlined.Description),
}

/** The Audio | Écrites switch shared by the Fatawa tab, Favoris and Search; counts are shown when given. */
@Composable
fun ContentKindSwitch(
    selected: ContentKind,
    onSelect: (ContentKind) -> Unit,
    modifier: Modifier = Modifier,
    counts: Map<ContentKind, Int> = emptyMap(),
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier.contentWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        ContentKind.entries.forEach { kind ->
            val label = stringResource(kind.label)
            val count = counts[kind]
            SegmentedButton(
                selected = kind == selected,
                onClick = { onSelect(kind) },
                shape = SegmentedButtonDefaults.itemShape(index = kind.ordinal, count = ContentKind.entries.size),
                icon = { Icon(kind.icon, contentDescription = null, modifier = Modifier.size(SegmentedButtonDefaults.IconSize)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (count == null) label else stringResource(Res.string.content_with_count, label, localizedNumber(count)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

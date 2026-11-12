package com.islamsenegal.ui.screens.player

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.player_about
import com.islamsenegal.shared.playlist_show_less
import com.islamsenegal.shared.playlist_show_more
import com.islamsenegal.ui.app.AppTheme
import org.jetbrains.compose.resources.stringResource

private const val COLLAPSED_LINES = 3
private val url = Regex("""https?://\S+[^\s.,;:!?)»]""")

/** The track's description under the player controls: three lines, expanded in place on demand. */
@Composable
internal fun TrackAbout(
    description: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val extended = AppTheme.extendedColors
    var expanded by rememberSaveable(description) { mutableStateOf(false) }
    var overflows by remember(description) { mutableStateOf(false) }
    val linkColor = MaterialTheme.colorScheme.primary
    val text = remember(description, linkColor, enabled) { if (enabled) linkify(description, linkColor) else AnnotatedString(description) }
    val canToggle = overflows || expanded

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(extended.cardBackground.copy(alpha = 0.6f))
            .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = if (canToggle) 4.dp else 16.dp)
            .animateContentSize(),
    ) {
        Text(
            text = stringResource(Res.string.player_about),
            modifier = Modifier.padding(end = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            // Catalogue text follows its own language: a French description stays left-aligned in the Arabic UI.
            textAlign = TextAlign.Start,
            color = extended.textSecondary,
            maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
        )
        if (canToggle) {
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.align(Alignment.End),
                enabled = enabled,
            ) {
                Text(stringResource(if (expanded) Res.string.playlist_show_less else Res.string.playlist_show_more))
            }
        }
    }
}

private fun linkify(
    text: String,
    color: Color,
): AnnotatedString =
    buildAnnotatedString {
        val style = TextLinkStyles(SpanStyle(color = color, textDecoration = TextDecoration.Underline))
        var start = 0
        url.findAll(text).forEach { match ->
            append(text.substring(start, match.range.first))
            withLink(LinkAnnotation.Url(match.value, style)) { append(match.value) }
            start = match.range.last + 1
        }
        append(text.substring(start))
    }

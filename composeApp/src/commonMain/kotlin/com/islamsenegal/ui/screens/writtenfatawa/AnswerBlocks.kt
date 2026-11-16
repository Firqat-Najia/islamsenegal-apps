package com.islamsenegal.ui.screens.writtenfatawa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.islamsenegal.fatawa.AnswerBlock
import com.islamsenegal.fatawa.AnswerHtml
import com.islamsenegal.fatawa.InlineStyle
import com.islamsenegal.fatawa.InlineText
import com.islamsenegal.fatawa.startsRightToLeft
import com.islamsenegal.ui.app.AppTheme

/** An answer or reference from the admin editor, as paragraphs, headings, quotes and lists. */
@Composable
fun AnswerBlocks(
    html: String,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(html) { AnswerHtml.blocks(html) }
    val body = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        blocks.forEach { block ->
            val text = block.firstText()
            InContentDirection(text) {
                Block(block, body.copy(textAlign = contentAlign(text)))
            }
        }
    }
}

/**
 * Lays a block out in its own reading direction: a French paragraph starts on
 * the left even in the Arabic interface, an Arabic verse on the right in the
 * French one, list markers and quote bars included.
 */
@Composable
fun InContentDirection(
    text: String,
    content: @Composable () -> Unit,
) {
    val direction = if (startsRightToLeft(text)) LayoutDirection.Rtl else LayoutDirection.Ltr
    // The box takes the full width, so its start edge is the content's start, not the parent's.
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Box(Modifier.fillMaxWidth()) { content() }
    }
}

/** Explicit side rather than Start: Start still followed the interface direction for French text in the Arabic interface. */
fun contentAlign(text: String): TextAlign = if (startsRightToLeft(text)) TextAlign.Right else TextAlign.Left

private fun AnswerBlock.firstText(): String =
    when (this) {
        is AnswerBlock.Paragraph -> text.text
        is AnswerBlock.Heading -> text.text
        is AnswerBlock.Quote -> text.text
        is AnswerBlock.NumberedList -> items.firstOrNull()?.text.orEmpty()
        is AnswerBlock.BulletList -> items.firstOrNull()?.text.orEmpty()
    }

@Composable
private fun Block(
    block: AnswerBlock,
    body: TextStyle,
) {
    when (block) {
        is AnswerBlock.Paragraph -> StyledText(block.text, body)
        is AnswerBlock.Heading ->
            StyledText(
                block.text,
                MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    textDirection = TextDirection.Content,
                    textAlign = body.textAlign,
                ),
            )
        is AnswerBlock.Quote -> Quote(block.text, body)
        is AnswerBlock.NumberedList ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                block.items.forEachIndexed { index, item -> ListRow(item, body) { NumberBadge(index + 1) } }
            }
        is AnswerBlock.BulletList ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                block.items.forEach { item -> ListRow(item, body) { Bullet() } }
            }
    }
}

@Composable
private fun StyledText(
    inline: InlineText,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val linkColor = MaterialTheme.colorScheme.primary
    val text = remember(inline, linkColor) { inline.toAnnotatedString(linkColor) }
    Text(text = text, style = style, color = style.color.takeOrElse { MaterialTheme.colorScheme.onSurface }, modifier = modifier)
}

private fun InlineText.toAnnotatedString(linkColor: Color): AnnotatedString =
    buildAnnotatedString {
        append(text)
        spans.forEach { span ->
            when (val style = span.style) {
                InlineStyle.Bold -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), span.start, span.end)
                InlineStyle.Italic -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), span.start, span.end)
                InlineStyle.Strikethrough -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), span.start, span.end)
                InlineStyle.Underline -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), span.start, span.end)
                is InlineStyle.Link ->
                    addLink(
                        LinkAnnotation.Url(
                            style.url,
                            TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                        ),
                        span.start,
                        span.end,
                    )
            }
        }
    }

@Composable
private fun Quote(
    text: InlineText,
    style: TextStyle,
) {
    Row(Modifier.height(IntrinsicSize.Min)) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
        StyledText(text, style.copy(color = AppTheme.extendedColors.textSecondary), Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun ListRow(
    item: InlineText,
    style: TextStyle,
    marker: @Composable () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        marker()
        StyledText(item, style, Modifier.weight(1f))
    }
}

@Composable
private fun NumberBadge(number: Int) {
    Box(
        modifier =
            Modifier
                .sizeIn(minWidth = 24.dp, minHeight = 24.dp)
                .clip(CircleShape)
                .background(AppTheme.extendedColors.tealMuted)
                .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            // Fatwa content is French: its numbering keeps Western digits in every interface language.
            text = number.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun Bullet() {
    Box(Modifier.sizeIn(minWidth = 24.dp, minHeight = 24.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .width(6.dp)
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

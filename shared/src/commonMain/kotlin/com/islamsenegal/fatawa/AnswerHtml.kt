package com.islamsenegal.fatawa

/** A block of a written fatwa's answer or reference. */
sealed interface AnswerBlock {
    data class Paragraph(
        val text: InlineText,
    ) : AnswerBlock

    data class Heading(
        val text: InlineText,
    ) : AnswerBlock

    data class Quote(
        val text: InlineText,
    ) : AnswerBlock

    data class NumberedList(
        val items: List<InlineText>,
    ) : AnswerBlock

    data class BulletList(
        val items: List<InlineText>,
    ) : AnswerBlock
}

/** Plain text with styled ranges; line breaks are '\n'. */
data class InlineText(
    val text: String,
    val spans: List<InlineSpan> = emptyList(),
)

data class InlineSpan(
    val start: Int,
    val end: Int,
    val style: InlineStyle,
)

sealed interface InlineStyle {
    data object Bold : InlineStyle

    data object Italic : InlineStyle

    data object Strikethrough : InlineStyle

    data object Underline : InlineStyle

    data class Link(
        val url: String,
    ) : InlineStyle
}

/**
 * Turns the HTML the admin's rich-text editor (Trix) and the CSV importer
 * produce into blocks of styled text. Image attachments are dropped; tags it
 * does not know lose their markup but keep their text; entities are decoded.
 */
object AnswerHtml {
    private val tag = Regex("<(/?)([a-zA-Z][a-zA-Z0-9]*)([^>]*)>")
    private val href = Regex("""href\s*=\s*("[^"]*"|'[^']*')""", RegexOption.IGNORE_CASE)
    private val paragraphBreak = Regex("""(?:\s*<br>\s*){2,}""")
    private val edgeBreaks = Regex("""^(?:\s*<br>)+|(?:<br>\s*)+$""")
    private val heading = Regex("h[1-6]")
    private val entity = Regex("&(#[0-9]+|#[xX][0-9a-fA-F]+|[a-zA-Z]+);")
    private val whitespace = Regex("[ \t\r\n]+")
    private val inlineTags = setOf("strong", "b", "em", "i", "u", "del", "s", "a")
    private val listTags = setOf("ul", "ol")
    private val namedEntities = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ")

    private enum class Kind { Paragraph, Heading, Quote }

    fun blocks(html: String): List<AnswerBlock> {
        val blocks = mutableListOf<AnswerBlock>()
        val text = StringBuilder()
        var kind = Kind.Paragraph
        var list: MutableList<InlineText>? = null
        var numbered = false
        var listDepth = 0
        var figureDepth = 0

        fun flushText() {
            val fragment = text.toString()
            text.clear()
            val current = list
            if (current != null) {
                inline(fragment)?.let(current::add)
                return
            }
            when (kind) {
                Kind.Paragraph -> fragment.split(paragraphBreak).mapNotNullTo(blocks) { inline(it)?.let(AnswerBlock::Paragraph) }
                Kind.Heading -> inline(fragment)?.let { blocks += AnswerBlock.Heading(it) }
                Kind.Quote -> inline(fragment)?.let { blocks += AnswerBlock.Quote(it) }
            }
        }

        fun closeList() {
            list?.takeIf { it.isNotEmpty() }?.let { blocks += if (numbered) AnswerBlock.NumberedList(it) else AnswerBlock.BulletList(it) }
            list = null
        }

        var position = 0
        for (match in tag.findAll(html)) {
            if (figureDepth == 0) text.append(html, position, match.range.first)
            position = match.range.last + 1
            val closing = match.groupValues[1] == "/"
            val name = match.groupValues[2].lowercase()
            when {
                name == "figure" -> figureDepth = (figureDepth + if (closing) -1 else 1).coerceAtLeast(0)
                figureDepth > 0 -> Unit
                name == "br" -> text.append("<br>")
                name in inlineTags -> text.append(normalizedInlineTag(name, closing, match.groupValues[3]))
                name in listTags && !closing -> {
                    flushText()
                    if (listDepth == 0) {
                        list = mutableListOf()
                        numbered = name == "ol"
                    }
                    listDepth++
                }
                name in listTags -> {
                    flushText()
                    listDepth = (listDepth - 1).coerceAtLeast(0)
                    if (listDepth == 0) closeList()
                }
                name == "li" -> flushText()
                list != null -> Unit
                name == "blockquote" -> {
                    flushText()
                    kind = if (closing) Kind.Paragraph else Kind.Quote
                }
                kind == Kind.Quote && (name == "div" || name == "p") -> if (closing) text.append("<br>")
                heading.matches(name) -> {
                    flushText()
                    kind = if (closing) Kind.Paragraph else Kind.Heading
                }
                name == "div" || name == "p" || name == "pre" -> flushText()
                else -> Unit
            }
        }
        if (figureDepth == 0) text.append(html, position, html.length)
        flushText()
        closeList()
        return blocks
    }

    private fun normalizedInlineTag(
        name: String,
        closing: Boolean,
        attributes: String,
    ): String {
        if (closing) return "</$name>"
        if (name != "a") return "<$name>"
        val target =
            href
                .find(attributes)
                ?.groupValues
                ?.get(1)
                ?.trim('"', '\'') ?: return "<a>"
        return "<a href=\"$target\">"
    }

    /** Styled text of a fragment holding only br and inline tags; null when nothing readable is left. */
    private fun inline(fragment: String): InlineText? {
        val trimmed = fragment.trim().replace(edgeBreaks, "").trim()
        val out = StringBuilder()
        val spans = mutableListOf<InlineSpan>()
        val open = mutableListOf<Pair<String, Pair<Int, InlineStyle?>>>()
        var position = 0
        for (match in tag.findAll(trimmed)) {
            appendText(out, trimmed.substring(position, match.range.first))
            position = match.range.last + 1
            val name = match.groupValues[2]
            when {
                name == "br" -> out.append('\n')
                match.groupValues[1] != "/" -> open += name to (out.length to style(name, match.groupValues[3]))
                else -> {
                    val index = open.indexOfLast { it.first == name }
                    if (index >= 0) {
                        val (start, style) = open.removeAt(index).second
                        if (style != null && out.length > start) spans += InlineSpan(start, out.length, style)
                    }
                }
            }
        }
        appendText(out, trimmed.substring(position))
        // Editors often start a paragraph with a non-breaking space; it is not meant to indent.
        val text = out.toString()
        val start = text.indexOfFirst { !it.isBlankChar() }
        if (start < 0) return null
        val end = text.indexOfLast { !it.isBlankChar() } + 1
        val kept =
            spans.mapNotNull { span ->
                val from = span.start.coerceIn(start, end) - start
                val to = span.end.coerceIn(start, end) - start
                if (to > from) span.copy(start = from, end = to) else null
            }
        return InlineText(text.substring(start, end), kept.sortedBy { it.start })
    }

    private fun style(
        name: String,
        attributes: String,
    ): InlineStyle? =
        when (name) {
            "strong", "b" -> InlineStyle.Bold
            "em", "i" -> InlineStyle.Italic
            "del", "s" -> InlineStyle.Strikethrough
            "u" -> InlineStyle.Underline
            "a" ->
                href
                    .find(attributes)
                    ?.groupValues
                    ?.get(1)
                    ?.trim('"')
                    ?.let { InlineStyle.Link(decode(it)) }
            else -> null
        }

    /** HTML collapses runs of whitespace into one space, and one space never follows another or a line break. */
    private fun appendText(
        out: StringBuilder,
        raw: String,
    ) {
        var text = decode(raw.replace(whitespace, " "))
        if (text.startsWith(' ') && (out.isEmpty() || out.last() == ' ' || out.last() == '\n')) text = text.drop(1)
        out.append(text)
    }

    private fun decode(text: String): String =
        text.replace(entity) { match ->
            val name = match.groupValues[1]
            when {
                name.startsWith("#x") || name.startsWith("#X") -> name.drop(2).toIntOrNull(16)?.let(::codePoint)
                name.startsWith("#") -> name.drop(1).toIntOrNull()?.let(::codePoint)
                else -> namedEntities[name]
            } ?: match.value
        }

    private fun codePoint(value: Int): String? =
        when {
            value in 0..0xFFFF -> value.toChar().toString()
            value <= 0x10FFFF -> {
                val offset = value - 0x10000
                charArrayOf((0xD800 + (offset shr 10)).toChar(), (0xDC00 + (offset and 0x3FF)).toChar()).concatToString()
            }
            else -> null
        }

    private fun Char.isBlankChar() = isWhitespace() || this == '\u00A0'
}

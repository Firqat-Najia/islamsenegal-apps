package com.islamsenegal.player

// An editor link keeps its destination: "Source (https://…)", or the bare URL when that is its text.
private val anchor =
    Regex("""<a\s[^>]*href\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val lineBreakTags = Regex("""<br\s*/?>|</(p|div|li|h[1-6])>""", RegexOption.IGNORE_CASE)
private val tags = Regex("<[^>]+>")
private val numericEntity = Regex("&#(\\d+);")
private val namedEntities =
    mapOf("&nbsp;" to " ", "&quot;" to "\"", "&#39;" to "'", "&apos;" to "'", "&lt;" to "<", "&gt;" to ">", "&amp;" to "&")
private val blankLines = Regex("\n{3,}")

// Telegram and WhatsApp mark bold as *text*; the bot copies channel posts with the markers in.
private val chatBold = Regex("""(?<![\p{L}\p{N}])\*(\S(?:[^*\n]*\S)?)\*(?![\p{L}\p{N}])""")
private val strayAsterisk = Regex("""(^|\s)\*+(?=\s|$)""", RegexOption.MULTILINE)

/** Turns a track description, plain text or editor HTML, into display text; null when nothing is left. */
fun plainDescription(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    var text = raw.replace("\r\n", "\n")
    if (tags.containsMatchIn(text)) {
        text =
            anchor.replace(text) {
                val (href, label) = it.destructured
                val shown = label.replace(tags, "").trim()
                if (shown.isEmpty() || shown == href) href else "$shown ($href)"
            }
        text = text.replace(lineBreakTags, "\n").replace(tags, "")
        text =
            numericEntity.replace(text) { entity ->
                entity.groupValues[1]
                    .toIntOrNull()
                    ?.takeIf { it in 1..0xFFFF }
                    ?.toChar()
                    ?.toString() ?: entity.value
            }
        namedEntities.forEach { (entity, value) -> text = text.replace(entity, value) }
    }
    return text
        .replace(chatBold, "$1")
        .replace(strayAsterisk, "$1")
        .lines()
        .joinToString("\n") { it.trim() }
        .replace(blankLines, "\n\n")
        .trim()
        .ifEmpty { null }
}

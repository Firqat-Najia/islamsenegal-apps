package com.islamsenegal.i18n

fun localizeDigits(
    text: String,
    languageTag: String,
): String {
    if (!languageTag.substringBefore('-').substringBefore('_').equals("ar", ignoreCase = true)) return text
    return text.map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
}

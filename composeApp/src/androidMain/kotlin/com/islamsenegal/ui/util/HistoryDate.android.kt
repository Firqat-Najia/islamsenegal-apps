package com.islamsenegal.ui.util

import java.text.DateFormat
import java.util.Date
import java.util.Locale

actual fun formatHistoryDate(
    epochMs: Long,
    languageTag: String,
): String = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.forLanguageTag(languageTag)).format(Date(epochMs))

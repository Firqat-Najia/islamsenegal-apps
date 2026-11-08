package com.islamsenegal.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale
import com.islamsenegal.i18n.localizeDigits

@Composable
fun localizedDigits(text: String): String = localizeDigits(text, Locale.current.toLanguageTag())

@Composable
fun localizedNumber(n: Number): String = localizedDigits(n.toString())

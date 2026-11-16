package com.islamsenegal.fatawa

/**
 * Whether a paragraph reads right to left: decided by its first letter, as
 * the Unicode bidi algorithm does. Fatwa content is French with Arabic
 * passages, whatever language the interface uses.
 */
fun startsRightToLeft(text: String): Boolean {
    val first = text.firstOrNull { it.isLetter() } ?: return false
    return first in '֐'..'ࣿ' || first in 'יִ'..'﷿' || first in 'ﹰ'..'﻿'
}

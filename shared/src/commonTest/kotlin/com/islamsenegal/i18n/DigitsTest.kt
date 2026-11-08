package com.islamsenegal.i18n

import kotlin.test.Test
import kotlin.test.assertEquals

class DigitsTest {
    @Test
    fun arabicUsesArabicIndicDigits() {
        assertEquals("٠١٢٣٤٥٦٧٨٩", localizeDigits("0123456789", "ar"))
    }

    @Test
    fun regionDoesNotMatter() {
        for (tag in listOf("ar-MA", "ar_SA", "AR")) {
            assertEquals("١٢", localizeDigits("12", tag), tag)
        }
    }

    @Test
    fun separatorsUntouched() {
        assertEquals("١:٠٢:٠٣", localizeDigits("1:02:03", "ar"))
        assertEquals("١.٢٥×", localizeDigits("1.25×", "ar"))
        assertEquals("#٠٧", localizeDigits("#07", "ar"))
    }

    @Test
    fun otherLanguagesUnchanged() {
        for (tag in listOf("fr", "fr-SN", "en", "es", "", "arn")) {
            assertEquals("12:34", localizeDigits("12:34", tag), tag)
        }
    }
}

package com.islamsenegal.fatawa

import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeIconKindTest {
    @Test
    fun matchesTheWebsiteKeywordsIgnoringCaseAndAccents() {
        mapOf(
            "Prière" to ThemeIconKind.Prayer,
            "La prière du voyageur" to ThemeIconKind.Prayer,
            "JEÛNE" to ThemeIconKind.Fasting,
            "Mariage et divorce" to ThemeIconKind.Marriage,
            "Zakat" to ThemeIconKind.Zakat,
            "Croyance" to ThemeIconKind.Creed,
            "Famille" to ThemeIconKind.Family,
            "Commerce" to ThemeIconKind.Commerce,
            "Transactions" to ThemeIconKind.Commerce,
            "Purification" to ThemeIconKind.Purification,
            "Travail" to ThemeIconKind.Work,
            "Divers" to ThemeIconKind.Book,
            "" to ThemeIconKind.Book,
        ).forEach { (name, kind) -> assertEquals(kind, ThemeIconKind.forThemeName(name), name) }
    }
}

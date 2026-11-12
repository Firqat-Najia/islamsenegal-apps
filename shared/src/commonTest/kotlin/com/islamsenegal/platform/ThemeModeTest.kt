package com.islamsenegal.platform

import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeModeTest {
    @Test
    fun defaultsToSystemWithoutSavedPreferences() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromPreferences(null, null))
    }

    @Test
    fun preservesExplicitLegacyChoices() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromPreferences(null, true))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromPreferences(null, false))
    }

    @Test
    fun savedModesTakePrecedenceOverLegacyChoices() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromPreferences(0, true))
        assertEquals(ThemeMode.DARK, ThemeMode.fromPreferences(1, false))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromPreferences(2, true))
    }

    @Test
    fun unknownSavedModeFallsBackToSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromPreferences(99, true))
    }
}

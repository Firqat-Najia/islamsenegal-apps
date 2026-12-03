package com.islamsenegal.desktop

import com.islamsenegal.platform.ThemeMode
import java.util.Locale
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopSettingsTest {
    @Test
    fun settingsPersistAndSystemLanguageRestoresTheStartupLocale() {
        val originalLocale = Locale.getDefault()
        val preferences = Preferences.userRoot().node("/islamsenegal-test/${UUID.randomUUID()}")
        try {
            val settings = DesktopSettings(preferences)
            settings.chooseAppearance(ThemeMode.DARK)
            settings.chooseLanguage(DesktopLanguage.Arabic)
            assertEquals("ar", Locale.getDefault().language)

            Locale.setDefault(originalLocale)
            val reopened = DesktopSettings(preferences)
            assertEquals(ThemeMode.DARK, reopened.appearance)
            assertEquals(DesktopLanguage.Arabic, reopened.language)
            assertEquals("ar", Locale.getDefault().language)
            reopened.chooseLanguage(DesktopLanguage.System)
            assertEquals(originalLocale, Locale.getDefault())
        } finally {
            Locale.setDefault(originalLocale)
            preferences.removeNode()
            preferences.flush()
        }
    }
}

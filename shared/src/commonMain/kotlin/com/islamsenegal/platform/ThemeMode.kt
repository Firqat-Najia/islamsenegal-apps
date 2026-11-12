package com.islamsenegal.platform

enum class ThemeMode(
    val preferenceValue: Int,
) {
    SYSTEM(0),
    DARK(1),
    LIGHT(2),
    ;

    companion object {
        fun fromPreferences(
            savedMode: Int?,
            legacyDarkMode: Boolean?,
        ): ThemeMode =
            when {
                savedMode != null -> entries.firstOrNull { it.preferenceValue == savedMode } ?: SYSTEM
                legacyDarkMode == true -> DARK
                legacyDarkMode == false -> LIGHT
                else -> SYSTEM
            }
    }
}

package com.islamsenegal.platform

import java.util.prefs.Preferences

actual class AppPreferences {
    private val preferences = Preferences.userRoot().node("com/islamsenegal/desktop")

    actual fun contains(key: String): Boolean = preferences.get(key, null) != null

    actual fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean = preferences.getBoolean(key, defaultValue)

    actual fun putBoolean(
        key: String,
        value: Boolean,
    ) = preferences.putBoolean(key, value)

    actual fun getInt(
        key: String,
        defaultValue: Int,
    ): Int = preferences.getInt(key, defaultValue)

    actual fun putInt(
        key: String,
        value: Int,
    ) = preferences.putInt(key, value)
}

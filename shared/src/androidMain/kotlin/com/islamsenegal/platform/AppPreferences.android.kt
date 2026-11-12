package com.islamsenegal.platform

import android.content.Context

actual class AppPreferences(
    private val context: Context,
) {
    private val prefs = context.getSharedPreferences("islam_senegal_prefs", Context.MODE_PRIVATE)

    actual fun contains(key: String): Boolean = prefs.contains(key)

    actual fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean = prefs.getBoolean(key, defaultValue)

    actual fun putBoolean(
        key: String,
        value: Boolean,
    ) {
        prefs.edit().putBoolean(key, value).apply()
    }

    actual fun getInt(
        key: String,
        defaultValue: Int,
    ): Int = prefs.getInt(key, defaultValue)

    actual fun putInt(
        key: String,
        value: Int,
    ) {
        prefs.edit().putInt(key, value).apply()
    }
}

package com.islamsenegal.platform

import platform.Foundation.NSUserDefaults

actual class AppPreferences {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun contains(key: String): Boolean = defaults.objectForKey(key) != null

    actual fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean =
        if (defaults.objectForKey(key) != null) {
            defaults.boolForKey(key)
        } else {
            defaultValue
        }

    actual fun putBoolean(
        key: String,
        value: Boolean,
    ) {
        defaults.setBool(value, forKey = key)
    }

    actual fun getInt(
        key: String,
        defaultValue: Int,
    ): Int =
        if (defaults.objectForKey(key) != null) {
            defaults.integerForKey(key).toInt()
        } else {
            defaultValue
        }

    actual fun putInt(
        key: String,
        value: Int,
    ) {
        defaults.setInteger(value.toLong(), forKey = key)
    }
}

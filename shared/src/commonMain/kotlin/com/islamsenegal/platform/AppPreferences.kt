package com.islamsenegal.platform

expect class AppPreferences {
    fun contains(key: String): Boolean

    fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean

    fun putBoolean(
        key: String,
        value: Boolean,
    )

    fun getInt(
        key: String,
        defaultValue: Int,
    ): Int

    fun putInt(
        key: String,
        value: Int,
    )
}

object PrefsKeys {
    const val ONBOARDING_COMPLETED = "onboarding_completed"
    const val DARK_MODE = "dark_mode"
    const val THEME_MODE = "theme_mode"
    const val FAVORITE_COUNT = "favorite_count"
    const val HAS_RATED = "has_rated"
    const val REVIEW_REQUESTED = "review_requested"
    const val PLAYBACK_SPEED = "playback_speed"
    const val HIGH_AUDIO_QUALITY = "high_audio_quality"
    const val FATAWA_CONTENT_KIND = "fatawa_content_kind"
}

package com.islamsenegal.platform

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

actual class AnalyticsTracker(
    context: Context,
) {
    private val analytics = FirebaseAnalytics.getInstance(context)

    actual fun logEvent(
        name: String,
        params: Map<String, String>,
    ) {
        val bundle =
            Bundle().apply {
                params.forEach { (key, value) -> putString(key, value) }
            }
        analytics.logEvent(name, bundle)
    }

    actual fun logScreenView(screenName: String) {
        val bundle =
            Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            }
        analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
    }
}

actual class CrashReporter {
    private val crashlytics = FirebaseCrashlytics.getInstance()

    actual fun recordException(throwable: Throwable) {
        crashlytics.recordException(throwable)
    }

    actual fun log(message: String) {
        crashlytics.log(message)
    }
}

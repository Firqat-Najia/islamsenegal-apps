package com.islamsenegal.platform

import co.touchlab.kermit.Logger

actual class AnalyticsTracker {
    actual fun logEvent(
        name: String,
        params: Map<String, String>,
    ) = Unit

    actual fun logScreenView(screenName: String) = Unit
}

actual class CrashReporter {
    actual fun recordException(throwable: Throwable) {
        Logger.e(throwable) { "Desktop application error" }
    }

    actual fun log(message: String) {
        Logger.d { message }
    }
}

actual class AdManager {
    actual fun initialize() = Unit
}

actual class ShareHandler {
    actual fun share(
        title: String,
        url: String,
    ) = Unit
}

actual class StoreReview {
    actual fun requestReview(): Boolean = false

    actual fun openStorePage() = Unit
}

actual fun getPlatform(): Platform =
    object : Platform {
        override val name: String = System.getProperty("os.name")
    }

package com.islamsenegal.platform

expect class AnalyticsTracker {
    fun logEvent(
        name: String,
        params: Map<String, String> = emptyMap(),
    )

    fun logScreenView(screenName: String)
}

expect class CrashReporter {
    fun recordException(throwable: Throwable)

    fun log(message: String)
}

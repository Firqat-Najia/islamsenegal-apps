package com.islamsenegal.platform

// iOS Firebase SDK will be added via CocoaPods/SPM
// For now, stub implementations that can be connected to Firebase iOS SDK

actual class AnalyticsTracker {
    actual fun logEvent(
        name: String,
        params: Map<String, String>,
    ) {
        // TODO: Connect to Firebase Analytics iOS SDK
        // FIRAnalytics.logEvent(withName: name, parameters: params)
    }

    actual fun logScreenView(screenName: String) {
        // TODO: Connect to Firebase Analytics iOS SDK
        // FIRAnalytics.logEvent(withName: "screen_view", parameters: ["screen_name": screenName])
    }
}

actual class CrashReporter {
    actual fun recordException(throwable: Throwable) {
        // TODO: Connect to Firebase Crashlytics iOS SDK
        // Crashlytics.crashlytics().record(error: error)
    }

    actual fun log(message: String) {
        // TODO: Connect to Firebase Crashlytics iOS SDK
        // Crashlytics.crashlytics().log(message)
    }
}

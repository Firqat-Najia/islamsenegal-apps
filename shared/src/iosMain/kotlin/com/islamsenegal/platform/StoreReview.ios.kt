package com.islamsenegal.platform

import platform.Foundation.NSURL
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindowScene

actual class StoreReview {
    actual fun requestReview(): Boolean {
        val scene =
            UIApplication.sharedApplication.connectedScenes
                .filterIsInstance<UIWindowScene>()
                .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
        if (scene != null) {
            SKStoreReviewController.requestReviewInScene(scene)
        } else {
            // The app uses the window-based lifecycle (AppDelegate, no scene manifest).
            @Suppress("DEPRECATION")
            SKStoreReviewController.requestReview()
        }
        return true
    }

    actual fun openStorePage() {
        val url = NSURL.URLWithString(STORE_URL) ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }

    private companion object {
        const val STORE_URL = "https://apps.apple.com/app/id6478451492?action=write-review"
    }
}

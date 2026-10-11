package com.islamsenegal.platform

import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

actual class ShareHandler {
    actual fun share(
        title: String,
        url: String,
    ) {
        val items = listOf(title, url)
        val activityController =
            UIActivityViewController(
                activityItems = items,
                applicationActivities = null,
            )
        val rootController = UIApplication.sharedApplication.keyWindow?.rootViewController
        rootController?.presentViewController(activityController, animated = true, completion = null)
    }
}

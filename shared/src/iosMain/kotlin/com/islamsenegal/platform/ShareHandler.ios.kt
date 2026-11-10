package com.islamsenegal.platform

import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.popoverPresentationController

actual class ShareHandler {
    @OptIn(ExperimentalForeignApi::class)
    actual fun share(
        title: String,
        url: String,
    ) {
        val items = listOf(url)
        val activityController =
            UIActivityViewController(
                activityItems = items,
                applicationActivities = null,
            )
        val rootController = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return
        activityController.popoverPresentationController?.apply {
            sourceView = rootController.view
            sourceRect = rootController.view.bounds
        }
        rootController.presentViewController(activityController, animated = true, completion = null)
    }
}

package com.islamsenegal.platform

import platform.Foundation.NSURL
import platform.SafariServices.SFSafariViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

actual class WebsiteViewer {
    private var ownedSafari: SFSafariViewController? = null
    private val session =
        WebsiteViewerSession<SFSafariViewController>(
            create = { url ->
                val destination = NSURL.URLWithString(url)
                if (destination == null || presenter() == null) null else SFSafariViewController(destination)
            },
            present = { viewer ->
                // Resolve after dismissal completes; the old Safari is no longer a valid presenter.
                presenter()?.let {
                    ownedSafari = viewer
                    it.presentViewController(viewer, animated = true, completion = null)
                }
            },
            dismiss = { viewer, completed ->
                val finish = {
                    if (ownedSafari == viewer) ownedSafari = null
                    completed()
                }
                if (viewer.presentingViewController != null) {
                    viewer.dismissViewControllerAnimated(false, finish)
                } else {
                    finish()
                }
            },
        )

    private fun presenter(): UIViewController? {
        var controller = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return null
        while (controller.presentedViewController != null && controller.presentedViewController != ownedSafari) {
            controller = controller.presentedViewController ?: return null
        }
        return controller
    }

    actual fun open(url: String): Boolean = session.open(url)

    actual fun dismiss() = session.dismiss()
}

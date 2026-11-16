package com.islamsenegal.platform

import android.app.Activity
import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.google.android.play.core.review.ReviewManagerFactory
import java.lang.ref.WeakReference

actual class StoreReview(
    private val context: Context,
) {
    // Play shows its review sheet over an activity; remember the one on screen.
    private var resumedActivity: WeakReference<Activity>? = null

    init {
        (context.applicationContext as Application).registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(activity: Activity) {
                    resumedActivity = WeakReference(activity)
                }

                override fun onActivityPaused(activity: Activity) {
                    if (resumedActivity?.get() === activity) resumedActivity = null
                }

                override fun onActivityCreated(
                    activity: Activity,
                    savedInstanceState: Bundle?,
                ) = Unit

                override fun onActivityStarted(activity: Activity) = Unit

                override fun onActivityStopped(activity: Activity) = Unit

                override fun onActivitySaveInstanceState(
                    activity: Activity,
                    outState: Bundle,
                ) = Unit

                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }

    actual fun requestReview(): Boolean {
        val activity = resumedActivity?.get() ?: return false
        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnSuccessListener { info ->
            manager.launchReviewFlow(activity, info)
        }
        return true
    }

    actual fun openStorePage() {
        // The Play Store app handles market://; without it, the web listing opens instead.
        try {
            open(MARKET_URL)
        } catch (_: ActivityNotFoundException) {
            open(WEB_URL)
        }
    }

    private fun open(url: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private companion object {
        const val MARKET_URL = "market://details?id=com.islam.senegal"
        const val WEB_URL = "https://play.google.com/store/apps/details?id=com.islam.senegal"
    }
}

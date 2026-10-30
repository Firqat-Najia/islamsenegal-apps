package com.islamsenegal.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

actual class WebsiteViewer(
    private val context: Context,
) {
    actual fun open(url: String): Boolean {
        val candidates =
            context.packageManager.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER),
                0,
            )
        val packages = candidates.map { it.activityInfo.packageName }.filter { it != context.packageName }.distinct()
        val defaultPackage =
            context.packageManager
                .resolveActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/")),
                    android.content.pm.PackageManager.MATCH_DEFAULT_ONLY,
                )?.activityInfo
                ?.packageName
                ?.takeIf { it in packages }
        val browsers = listOfNotNull(defaultPackage) + packages.filter { it != defaultPackage }
        for (browser in browsers) {
            val intent =
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .setPackage(browser)
                    .addCategory(Intent.CATEGORY_BROWSABLE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // The candidate may have been disabled or removed since discovery.
            } catch (_: SecurityException) {
                // Try another installed browser before reporting failure for retry.
            }
        }
        return false
    }

    actual fun dismiss() {
        // The external browser owns its task; an incoming app link already foregrounds this app.
    }
}

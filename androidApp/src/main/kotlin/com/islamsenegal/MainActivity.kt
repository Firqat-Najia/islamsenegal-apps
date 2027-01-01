package com.islamsenegal

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.islamsenegal.links.IncomingTrackLinks
import com.islamsenegal.links.TrackLinkInbox
import com.islamsenegal.platform.WebsiteViewer
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.retry_text
import com.islamsenegal.shared.track_link_error
import com.islamsenegal.ui.app.IslamSenegalApp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

class MainActivity : ComponentActivity() {
    private var installReferrer: DeferredTrackLink? = null
    private var browserRequest = 0L
    private var browserError: AlertDialog? = null

    override fun onNewIntent(intent: Intent) {
        clearNavigationDeepLinkExtras(intent)
        super.onNewIntent(intent)
        setIntent(intent)
        handleLink(intent)
    }

    private fun handleLink(intent: Intent) {
        if (intent.action != Intent.ACTION_VIEW) return
        val request = ++browserRequest
        browserError?.dismiss()
        browserError = null
        val value = intent.dataString ?: return
        if (IncomingTrackLinks.open(value)) return
        val uri = intent.data ?: return
        // Older Android static patterns can claim the /track/ family, but cannot
        // exclude deeper routes. Keep those browser-owned rather than opening Home.
        if (uri.scheme == "https" &&
            uri.host == "islamsenegal.com" &&
            uri.port in listOf(-1, 443) &&
            uri.userInfo == null &&
            uri.path?.startsWith("/track/") == true
        ) {
            IncomingTrackLinks.cancelForBrowser()
            openUnsupportedTrack(value, request)
        }
    }

    private fun openUnsupportedTrack(
        url: String,
        request: Long,
    ) {
        if (browserRequest != request) return
        if (WebsiteViewer(applicationContext).open(url)) return
        lifecycleScope.launch {
            val message = getString(Res.string.track_link_error)
            val retry = getString(Res.string.retry_text)
            if (browserRequest != request) return@launch
            browserError =
                AlertDialog
                    .Builder(this@MainActivity)
                    .setMessage(message)
                    .setPositiveButton(retry) { _, _ -> openUnsupportedTrack(url, request) }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("handled_track_intent", intent.dataString)
        val links = IncomingTrackLinks.save()
        outState.putString("pending_track_link", links.pendingUrl)
        outState.putBoolean("received_direct_link", links.receivedDirectLink)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        ++browserRequest
        browserError?.dismiss()
        installReferrer?.close()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearNavigationDeepLinkExtras(intent)
        savedInstanceState?.let {
            IncomingTrackLinks.restore(TrackLinkInbox.SavedState(it.getString("pending_track_link"), it.getBoolean("received_direct_link")))
        }
        if (savedInstanceState == null || intent.dataString != savedInstanceState.getString("handled_track_intent")) {
            handleLink(intent)
        }
        installReferrer = DeferredTrackLink(applicationContext).also { it.read() }
        enableEdgeToEdge()
        setContent {
            IslamSenegalApp()
        }
    }

    private fun clearNavigationDeepLinkExtras(intent: Intent) {
        try {
            NAV_DEEP_LINK_EXTRAS.forEach(intent::removeExtra)
        } catch (_: RuntimeException) {
            // Before Android 13, one extra of a class this app does not have makes them all unreadable.
            intent.replaceExtras(null as Bundle?)
        }
    }

    private companion object {
        val NAV_DEEP_LINK_EXTRAS =
            listOf(
                "android-support-nav:controller:deepLinkIds",
                "android-support-nav:controller:deepLinkArgs",
                "android-support-nav:controller:deepLinkExtras",
            )
    }
}

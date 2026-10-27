package com.islamsenegal

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.islamsenegal.links.IncomingTrackLinks
import com.islamsenegal.links.TrackLinks
import com.islamsenegal.ui.app.IslamSenegalApp

class MainActivity : ComponentActivity() {
    private var installReferrer: DeferredTrackLink? = null

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLink(intent)
    }

    private fun handleLink(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) intent.dataString?.let(IncomingTrackLinks::open)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("handled_track_intent", intent.dataString)
        IncomingTrackLinks.requests.value?.let {
            outState.putString("pending_track_link", TrackLinks.url(it.trackId))
        }
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        installReferrer?.close()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null || intent.dataString != savedInstanceState.getString("handled_track_intent")) {
            handleLink(intent)
        } else if (IncomingTrackLinks.requests.value == null) {
            savedInstanceState.getString("pending_track_link")?.let(IncomingTrackLinks::open)
        }
        installReferrer = DeferredTrackLink(applicationContext).also { it.read() }
        enableEdgeToEdge()
        setContent {
            IslamSenegalApp()
        }
    }
}

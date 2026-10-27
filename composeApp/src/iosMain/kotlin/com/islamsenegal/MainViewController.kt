package com.islamsenegal

import androidx.compose.ui.window.ComposeUIViewController
import com.islamsenegal.links.IncomingTrackLinks
import com.islamsenegal.links.TrackLinks
import com.islamsenegal.ui.app.IslamSenegalApp

fun openTrackLink(url: String): Boolean = IncomingTrackLinks.open(url)

fun openDeferredTrackLink(url: String) {
    TrackLinks.parse(url)?.let(IncomingTrackLinks::openDeferred)
}

// Name is the entry point called from Swift (iosApp)
@Suppress("ktlint:standard:function-naming")
fun MainViewController() = ComposeUIViewController { IslamSenegalApp() }

package com.islamsenegal

import androidx.compose.ui.window.ComposeUIViewController
import com.islamsenegal.links.IncomingTrackLinks
import com.islamsenegal.ui.app.IslamSenegalApp

fun openTrackLink(url: String): Boolean = IncomingTrackLinks.open(url)

// Name is the entry point called from Swift (iosApp)
@Suppress("ktlint:standard:function-naming")
fun MainViewController() = ComposeUIViewController { IslamSenegalApp() }

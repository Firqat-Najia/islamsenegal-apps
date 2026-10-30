package com.islamsenegal

import androidx.compose.ui.window.ComposeUIViewController
import com.islamsenegal.links.IncomingLinkHandler
import com.islamsenegal.links.IncomingTrackLinks
import com.islamsenegal.platform.WebsiteViewer
import com.islamsenegal.ui.app.IslamSenegalApp
import org.koin.mp.KoinPlatform

fun openTrackLink(url: String): Boolean =
    IncomingLinkHandler(
        IncomingTrackLinks,
        KoinPlatform.getKoin().get<WebsiteViewer>()::open,
    ).open(url)

// Name is the entry point called from Swift (iosApp)
@Suppress("ktlint:standard:function-naming")
fun MainViewController() = ComposeUIViewController { IslamSenegalApp() }

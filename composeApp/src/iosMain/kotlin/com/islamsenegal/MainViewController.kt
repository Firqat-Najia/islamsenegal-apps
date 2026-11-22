package com.islamsenegal

import androidx.compose.ui.window.ComposeUIViewController
import co.touchlab.kermit.Logger
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.links.IncomingLinkHandler
import com.islamsenegal.links.IncomingTrackLinks
import com.islamsenegal.platform.WebsiteViewer
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.ui.app.IslamSenegalApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

private val pushScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

fun observeFirstPlayback(onFirstPlayback: () -> Unit) {
    val player = KoinPlatform.getKoin().get<AudioPlayerController>()
    pushScope.launch {
        player.playbackEvents.first { it.playing }
        onFirstPlayback()
    }
}

fun registerPushToken(token: String) {
    val api = KoinPlatform.getKoin().get<IslamSenegalApi>()
    pushScope.launch {
        try {
            api.registerNotificationToken(token, "apple")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e("FCM", e) { "Failed to register notification token" }
        }
    }
}

fun openTrackLink(url: String): Boolean =
    IncomingLinkHandler(
        IncomingTrackLinks,
        KoinPlatform.getKoin().get<WebsiteViewer>()::open,
    ).open(url)

// Name is the entry point called from Swift (iosApp)
@Suppress("ktlint:standard:function-naming")
fun MainViewController() = ComposeUIViewController { IslamSenegalApp() }

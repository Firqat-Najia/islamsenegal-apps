package com.islamsenegal.platform

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

actual class AdManager {
    actual fun initialize() {
        // TODO: Initialize Google Mobile Ads iOS SDK
        // GADMobileAds.sharedInstance().start(completionHandler: nil)
    }
}

@Composable
actual fun BannerAdView(modifier: Modifier) {
    // TODO: Implement with UIKitView wrapping GADBannerView
    // For now, placeholder
    androidx.compose.foundation.layout.Spacer(
        modifier = modifier.fillMaxWidth().height(50.dp)
    )
}

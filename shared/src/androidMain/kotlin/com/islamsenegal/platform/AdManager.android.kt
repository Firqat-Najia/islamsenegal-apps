package com.islamsenegal.platform

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds

actual class AdManager(private val context: Context) {
    actual fun initialize() {
        MobileAds.initialize(context) {}
    }
}

@Composable
actual fun BannerAdView(modifier: Modifier) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = "ca-app-pub-4765538302983367/4787565139"
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}

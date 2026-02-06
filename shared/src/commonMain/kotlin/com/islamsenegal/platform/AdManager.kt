package com.islamsenegal.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

expect class AdManager {
    fun initialize()
}

@Composable
expect fun BannerAdView(modifier: Modifier = Modifier)

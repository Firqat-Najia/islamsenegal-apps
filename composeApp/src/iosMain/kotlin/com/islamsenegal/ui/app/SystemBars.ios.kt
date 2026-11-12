package com.islamsenegal.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle

@Composable
actual fun SystemBarsAppearance(darkTheme: Boolean) {
    LaunchedEffect(darkTheme) {
        // On the first composition the Compose view is not in a key window yet; it is once a frame is drawn.
        withFrameNanos { }
        // The default status bar style, and system UI such as alerts, follow the window's interface style.
        UIApplication.sharedApplication.keyWindow?.overrideUserInterfaceStyle =
            if (darkTheme) UIUserInterfaceStyle.UIUserInterfaceStyleDark else UIUserInterfaceStyle.UIUserInterfaceStyleLight
    }
}

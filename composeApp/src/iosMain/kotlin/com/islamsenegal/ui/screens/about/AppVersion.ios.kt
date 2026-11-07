package com.islamsenegal.ui.screens.about

import androidx.compose.runtime.Composable
import platform.Foundation.NSBundle

@Composable
actual fun appVersionLabel(): String {
    val info = NSBundle.mainBundle.infoDictionary
    return "${info?.get("CFBundleShortVersionString")} (${info?.get("CFBundleVersion")})"
}

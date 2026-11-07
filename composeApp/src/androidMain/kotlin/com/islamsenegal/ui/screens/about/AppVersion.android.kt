package com.islamsenegal.ui.screens.about

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun appVersionLabel(): String {
    val context = LocalContext.current
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    val buildNumber =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    return "${info.versionName} ($buildNumber)"
}

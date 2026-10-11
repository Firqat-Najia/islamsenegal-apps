package com.islamsenegal

import androidx.compose.ui.window.ComposeUIViewController
import com.islamsenegal.ui.app.IslamSenegalApp

// Name is the entry point called from Swift (iosApp)
@Suppress("ktlint:standard:function-naming")
fun MainViewController() = ComposeUIViewController { IslamSenegalApp() }

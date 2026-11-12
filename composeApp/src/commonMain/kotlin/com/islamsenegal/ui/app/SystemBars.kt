package com.islamsenegal.ui.app

import androidx.compose.runtime.Composable

/** Matches the status and navigation bar icons to the app's own theme, which can differ from the system's. */
@Composable
expect fun SystemBarsAppearance(darkTheme: Boolean)

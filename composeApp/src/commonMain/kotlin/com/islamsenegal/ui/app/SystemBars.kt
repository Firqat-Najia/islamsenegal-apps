package com.islamsenegal.ui.app

import androidx.compose.runtime.Composable
import com.islamsenegal.platform.ThemeMode

/** Android uses the resolved palette for its bar icons. iOS uses the mode to apply or clear the window override. */
@Composable
expect fun SystemBarsAppearance(
    mode: ThemeMode,
    darkTheme: Boolean,
)

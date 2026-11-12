package com.islamsenegal.ui.components.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Lists and reading text stop at a comfortable width on tablets, centred; backgrounds stay full-bleed.
val ContentMaxWidth = 680.dp

fun Modifier.contentWidth(): Modifier = fillMaxWidth().wrapContentWidth().widthIn(max = ContentMaxWidth).fillMaxWidth()

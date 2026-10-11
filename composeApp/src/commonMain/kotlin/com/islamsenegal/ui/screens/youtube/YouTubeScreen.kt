package com.islamsenegal.ui.screens.youtube

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubeScreen(
    videoId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("YouTube") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("\u2190", fontSize = 20.sp)
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        // Platform-specific YouTube player will be added in Phase 9
        YouTubePlayerView(
            videoId = videoId,
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}

@Composable
expect fun YouTubePlayerView(
    videoId: String,
    modifier: Modifier = Modifier,
)

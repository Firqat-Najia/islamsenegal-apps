@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.islamsenegal.ui.screens.youtube

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.UIKitView
import platform.Foundation.NSURLRequest
import platform.Foundation.NSURL
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration

@Composable
actual fun YouTubePlayerView(videoId: String, modifier: Modifier) {
    UIKitView(
        modifier = modifier,
        factory = {
            val configuration = WKWebViewConfiguration().apply {
                allowsInlineMediaPlayback = true
                mediaTypesRequiringUserActionForPlayback = 0u // No user action required
            }
            WKWebView(frame = kotlinx.cinterop.cValue { }, configuration = configuration).apply {
                val html = """
                    <html>
                    <body style="margin:0;padding:0;">
                    <iframe width="100%" height="100%"
                        src="https://www.youtube.com/embed/$videoId?autoplay=1&playsinline=1"
                        frameborder="0"
                        allow="autoplay; encrypted-media"
                        allowfullscreen>
                    </iframe>
                    </body>
                    </html>
                """.trimIndent()
                loadHTMLString(html, baseURL = null)
            }
        }
    )
}

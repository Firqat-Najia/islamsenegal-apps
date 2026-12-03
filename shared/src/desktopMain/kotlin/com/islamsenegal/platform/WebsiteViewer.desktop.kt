package com.islamsenegal.platform

import java.awt.Desktop
import java.io.IOException
import java.net.URI

actual class WebsiteViewer {
    actual fun open(url: String): Boolean {
        val destination = runCatching { URI.create(url) }.getOrNull() ?: return false
        if (destination.scheme !in setOf("http", "https") || !Desktop.isDesktopSupported()) return false
        val desktop = Desktop.getDesktop()
        if (!desktop.isSupported(Desktop.Action.BROWSE)) return false

        return try {
            desktop.browse(destination)
            true
        } catch (_: IOException) {
            false
        }
    }

    actual fun dismiss() = Unit
}

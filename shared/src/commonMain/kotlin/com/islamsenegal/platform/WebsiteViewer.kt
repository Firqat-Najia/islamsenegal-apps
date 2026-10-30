package com.islamsenegal.platform

// Present website content through a browser-owned surface, without re-entering app links.
expect class WebsiteViewer {
    fun open(url: String): Boolean

    fun dismiss()
}

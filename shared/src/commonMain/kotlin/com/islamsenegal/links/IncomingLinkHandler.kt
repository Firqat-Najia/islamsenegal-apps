package com.islamsenegal.links

class IncomingLinkHandler(
    private val inbox: TrackLinkInbox,
    private val openWebsite: (String) -> Boolean,
) {
    fun open(url: String): Boolean {
        if (inbox.open(url)) return true
        if (!AppLinks.isWebsiteUrl(url)) return false
        inbox.cancelForBrowser()
        return openWebsite(url)
    }
}

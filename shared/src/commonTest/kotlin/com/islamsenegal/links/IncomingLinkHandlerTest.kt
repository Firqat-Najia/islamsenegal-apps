package com.islamsenegal.links

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IncomingLinkHandlerTest {
    @Test
    fun rejectedOwnOriginLinksUseWebsiteInsteadOfSilentlyOpeningHome() {
        for (path in listOf("/track/abc", "/track/0", "/track/9223372036854775808", "/track/7/", "/track/7/name/embed", "/author/7")) {
            val inbox = TrackLinkInbox()
            inbox.openDeferred(42)
            val viewed = mutableListOf<String>()
            val handler =
                IncomingLinkHandler(inbox) {
                    viewed += it
                    true
                }
            val url = "https://islamsenegal.com$path?utm=1#context"
            assertTrue(handler.open(url))
            assertEquals(listOf(url), viewed)
            assertNull(inbox.requests.value)
            inbox.openDeferred(99)
            assertEquals(LinkTarget.BackendTrack(99), inbox.requests.value?.target)
        }
    }

    @Test
    fun validDirectLinksDoNotBrowseAndTheirPrioritySurvivesRejectedJunk() {
        val inbox = TrackLinkInbox()
        val handler = IncomingLinkHandler(inbox) { true }
        assertTrue(handler.open("https://islamsenegal.com/"))
        assertEquals(LinkTarget.Home, inbox.requests.value?.target)
        inbox.complete(inbox.requests.value!!)
        assertTrue(handler.open("https://islamsenegal.com/track/abc"))
        inbox.openDeferred(99)
        assertNull(inbox.requests.value)
    }

    @Test
    fun foreignOrMalformedOriginsCannotCancelPendingLinkOrOpenBrowser() {
        val inbox = TrackLinkInbox()
        inbox.openDeferred(42)
        val handler = IncomingLinkHandler(inbox) { error("Untrusted origin must not browse") }
        for (url in listOf(
            "garbage",
            "https://evil.com/track/abc",
            "http://islamsenegal.com/track/abc",
            "https://www.islamsenegal.com/track/abc",
            "https://user@islamsenegal.com/track/abc",
        )) {
            assertFalse(handler.open(url))
            assertEquals(LinkTarget.BackendTrack(42), inbox.requests.value?.target)
        }
    }

    @Test
    fun unavailableBrowserReportsFailureWithoutInventingAnAppDestination() {
        val inbox = TrackLinkInbox()
        assertFalse(IncomingLinkHandler(inbox) { false }.open("https://islamsenegal.com/track/abc"))
        assertNull(inbox.requests.value)
        assertFalse(inbox.save().receivedDirectLink)
    }
}

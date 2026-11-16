package com.islamsenegal.links

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WrittenFatwaLinksTest {
    @Test
    fun writtenFatwaLinkUsesThePublicWebsiteAndAnExactPositiveId() {
        val target = LinkTarget.WrittenFatwa(41)
        val url = AppLinks.url(target)
        assertEquals("https://islamsenegal.com/f/41", url)
        assertEquals(target, AppLinks.parse(url))
        listOf(
            "https://islamsenegal.com/f/0",
            "https://islamsenegal.com/f/041",
            "https://islamsenegal.com/f/2147483648",
            "https://islamsenegal.com/f/41/extra",
            "https://islamsenegal.com/f/",
            "http://islamsenegal.com/f/41",
            "https://app.islamsenegal.com/f/41",
        ).forEach { assertNull(AppLinks.parse(it), it) }
    }

    @Test
    fun writtenFatwaLinkOpensTheReadingScreenWithoutLoadingAudio() =
        runTest {
            val inbox = TrackLinkInbox()
            assertTrue(inbox.open("https://islamsenegal.com/f/41"))
            val events = mutableListOf<String>()
            val handler =
                LinkRequestHandler(
                    inbox = inbox,
                    fetchTrack = { error("Unexpected track fetch") },
                    openHome = { error("Unexpected Home navigation") },
                    openPlaylist = { error("Unexpected Playlist navigation") },
                    openWrittenFatwa = { events += "written fatwa $it" },
                    openPlayer = { error("Unexpected playback change") },
                    onFailure = { error("Unexpected link failure") },
                    resolveWebTrack = { error("Unexpected track resolution") },
                    openWebsite = { error("Unexpected browser navigation") },
                    dismissWebsite = { events += "dismiss website" },
                )

            handler.handle(requireNotNull(inbox.requests.value))

            assertEquals(listOf("written fatwa 41", "dismiss website"), events)
            assertNull(inbox.requests.value)
        }
}

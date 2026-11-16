package com.islamsenegal.links

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaylistLinksTest {
    @Test
    fun playlistLinkUsesThePublicWebsiteAndAnExactPositiveId() {
        val target = LinkTarget.Playlist(42)
        val url = AppLinks.url(target)
        assertEquals("https://islamsenegal.com/p/42", url)
        assertEquals(target, AppLinks.parse(url))
        listOf(
            "https://islamsenegal.com/p/0",
            "https://islamsenegal.com/p/042",
            "https://islamsenegal.com/p/2147483648",
            "https://islamsenegal.com/p/42/track",
            "https://app.islamsenegal.com/p/42",
        ).forEach { assertNull(AppLinks.parse(it), it) }
    }

    @Test
    fun playlistLinkRestoresAndNavigatesWithoutLoadingAudio() =
        runTest {
            val pending = TrackLinkInbox()
            assertTrue(pending.open("https://islamsenegal.com/p/42"))
            val inbox = TrackLinkInbox()
            inbox.restore(pending.save())
            val events = mutableListOf<String>()
            val handler =
                LinkRequestHandler(
                    inbox = inbox,
                    fetchTrack = { error("Unexpected track fetch") },
                    openHome = { error("Unexpected Home navigation") },
                    openPlaylist = { events += "playlist $it" },
                    openWrittenFatwa = { error("Unexpected written fatwa navigation") },
                    openPlayer = { error("Unexpected playback change") },
                    onFailure = { error("Unexpected link failure") },
                    resolveWebTrack = { error("Unexpected track resolution") },
                    openWebsite = { error("Unexpected browser navigation") },
                    dismissWebsite = { events += "dismiss website" },
                )

            handler.handle(requireNotNull(inbox.requests.value))

            assertEquals(listOf("playlist 42", "dismiss website"), events)
            assertNull(inbox.requests.value)
        }
}

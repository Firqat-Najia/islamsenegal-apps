package com.islamsenegal.links

import com.islamsenegal.player.PlayerTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrackLinksTest {
    @Test
    fun parsesOnlyTrackLinksOnOurHttpsOrigin() {
        assertEquals(42, TrackLinks.parse("https://islamsenegal.com/a/42"))
        assertEquals(42, TrackLinks.parse("https://islamsenegal.com/a/42?utm_source=share#player"))
        assertEquals(Int.MAX_VALUE, TrackLinks.parse("https://islamsenegal.com/a/${Int.MAX_VALUE}"))
        listOf(
            "",
            "garbage",
            "http://islamsenegal.com/a/42",
            "https://evil.com/a/42",
            "https://islamsenegal.com.evil.com/a/42",
            "https://islamsenegal.com@evil.com/a/42",
            "https://user@islamsenegal.com/a/42",
            "https://islamsenegal.com:444/a/42",
            "https://islamsenegal.com:invalid/a/42",
            "https://[invalid/a/42",
            "https://islamsenegal.com/track/42",
            "https://islamsenegal.com/a/0",
            "https://islamsenegal.com/a/042",
            "https://islamsenegal.com/a/-1",
            "https://islamsenegal.com/a/2147483648",
            "https://islamsenegal.com/a/42/extra",
            "https://islamsenegal.com/a/42/",
            "https://islamsenegal.com/a/1.5",
            "https://islamsenegal.com/a/%34%32",
        ).forEach { assertNull(TrackLinks.parse(it), it) }
    }

    @Test
    fun parsesPlayReferrerWithoutConfusingItWithAWebId() {
        assertEquals(42, TrackLinks.parseReferrer("track=42"))
        assertEquals(42, TrackLinks.parseReferrer("utm_source=share&track=42"))
        listOf("", "track=", "track=0", "track=-1", "track=2147483648", "track=1&track=2", "track=abc", "track=%invalid")
            .forEach { assertNull(TrackLinks.parseReferrer(it), it) }
    }

    @Test
    fun formatsTitleAndWebLinkOrAudioFallback() {
        val track = PlayerTrack(42, "العنوان", "", "https://cdn/audio.mp3", null)
        assertEquals("العنوان\nhttps://islamsenegal.com/a/42", TrackLinks.formatShare(track, true))
        assertEquals("العنوان\nhttps://cdn/audio.mp3", TrackLinks.formatShare(track, false))
        assertEquals("العنوان\nhttps://cdn/audio.mp3", TrackLinks.formatShare(track.copy(id = 0), true))
        assertNull(TrackLinks.url(-1))
    }

    @Test
    fun retainsColdLinkAndIgnoresDeferredLinkAfterDirectLink() {
        val inbox = TrackLinkInbox()
        inbox.openDeferred(1)
        assertEquals(LinkTarget.BackendTrack(1), inbox.requests.value?.target)
        assertTrue(inbox.open("https://islamsenegal.com/a/42"))
        val request = inbox.requests.value!!
        inbox.openDeferred(2)
        assertEquals(request, inbox.requests.value)
        assertFalse(inbox.open("https://evil.com/a/1"))
        assertEquals(request, inbox.requests.value)
        inbox.complete(request)
        assertNull(inbox.requests.value)
    }

    @Test
    fun oldCompletionCannotClearNewLinkAndRepeatedLinksAreDistinct() {
        val inbox = TrackLinkInbox()
        inbox.open("https://islamsenegal.com/a/42")
        val old = inbox.requests.value!!
        inbox.open("https://islamsenegal.com/a/42")
        val new = inbox.requests.value!!
        assertNotEquals(old, new)
        inbox.complete(old)
        assertEquals(new, inbox.requests.value)
    }
}

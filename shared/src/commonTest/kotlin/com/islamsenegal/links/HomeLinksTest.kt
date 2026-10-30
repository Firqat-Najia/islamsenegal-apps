package com.islamsenegal.links

import com.islamsenegal.player.PlayerTrack
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeLinksTest {
    @Test
    fun homePathsAreExactAndOnOurOrigin() {
        listOf(
            "https://islamsenegal.com",
            "https://islamsenegal.com/",
            "https://islamsenegal.com/?utm=1#top",
            "https://islamsenegal.com/open/home",
        ).forEach {
            assertEquals(LinkTarget.Home, AppLinks.parse(it), it)
        }
        listOf(
            "http://islamsenegal.com/",
            "https://www.islamsenegal.com/",
            "https://islamsenegal.com/open/home/",
            "https://islamsenegal.com/open/home/choices",
            "https://user@islamsenegal.com/",
            "https://islamsenegal.com/artist/1",
        ).forEach {
            assertNull(AppLinks.parse(it), it)
        }
    }

    @Test
    fun pendingHomeSurvivesOnboardingAndFreshProcessRestoration() {
        val inbox = TrackLinkInbox()
        inbox.openDeferred(42)
        inbox.open("https://islamsenegal.com/")
        val restored = TrackLinkInbox()
        restored.restore(inbox.save())
        restored.openDeferred(12)
        assertEquals(LinkTarget.Home, restored.requests.value?.target)
        val direct = restored.requests.value!!
        restored.complete(direct)
        val completed = TrackLinkInbox()
        completed.restore(restored.save())
        completed.openDeferred(99)
        assertNull(completed.requests.value)
    }

    @Test
    fun deferredTrackRetainsItsSourceAcrossRecreation() {
        val inbox = TrackLinkInbox()
        inbox.openDeferred(42)
        val restored = TrackLinkInbox()
        restored.restore(inbox.save())
        restored.open("https://islamsenegal.com/")
        restored.restore(inbox.save())
        assertEquals(LinkTarget.Home, restored.requests.value?.target)
        assertFalse(restored.open("https://evil.com/"))
    }

    @Test
    fun homePreservesAudioAndRequestsOnlyNavigation() =
        runTest {
            val inbox = TrackLinkInbox()
            inbox.open("https://islamsenegal.com/")
            val events = mutableListOf<String>()
            var audio = "existing queue playing"
            val handler =
                LinkRequestHandler(inbox, { error("Home must not fetch") }, { events += "clear details; Home first tab; close sheet" }, {
                    audio =
                        "replaced"
                }, { events += "error" })
            handler.handle(inbox.requests.value!!)
            assertEquals("existing queue playing", audio)
            assertEquals(listOf("clear details; Home first tab; close sheet"), events)
            assertNull(inbox.requests.value)
        }

    @Test
    fun staleOrCancelledFetchCannotReplaceNewHome() =
        runTest {
            for (cancel in listOf(false, true)) {
                val inbox = TrackLinkInbox()
                val late = CompletableDeferred<PlayerTrack>()
                val events = mutableListOf<String>()
                val handler =
                    LinkRequestHandler(inbox, { withContext(NonCancellable) { late.await() } }, { events += "home" }, {
                        events +=
                            "track ${it.id}"
                    }, { events += "error" })
                inbox.open("https://islamsenegal.com/a/42")
                val job = launch { handler.handle(inbox.requests.value!!) }
                runCurrent()
                inbox.open("https://islamsenegal.com/")
                handler.handle(inbox.requests.value!!)
                if (cancel) job.cancel()
                late.complete(PlayerTrack(42, "track", "", "audio.mp3", null))
                job.join()
                assertEquals(listOf("home"), events)
            }
        }

    @Test
    fun failedFetchPreservesAudioAndRetryLoadsOnlyAfterSuccess() =
        runTest {
            val inbox = TrackLinkInbox()
            var succeeds = false
            var audio = "existing"
            var failed: TrackLinkInbox.Request? = null
            val handler =
                LinkRequestHandler(inbox, {
                    check(succeeds)
                    PlayerTrack(it, "track", "", "audio.mp3", null)
                }, {}, { audio = "paused ${it.id}" }, { failed = it })
            inbox.open("https://islamsenegal.com/a/42")
            handler.handle(inbox.requests.value!!)
            assertEquals("existing", audio)
            assertTrue(failed != null)
            succeeds = true
            inbox.retry(failed!!)
            handler.handle(inbox.requests.value!!)
            assertEquals("paused 42", audio)
            inbox.open("https://islamsenegal.com/")
            inbox.retry(failed!!)
            assertEquals(LinkTarget.Home, inbox.requests.value?.target)
        }

    @Test
    fun lateFailureCannotShowErrorAfterNewTrackHasLoaded() =
        runTest {
            val inbox = TrackLinkInbox()
            val late = CompletableDeferred<Unit>()
            val events = mutableListOf<String>()
            val handler =
                LinkRequestHandler(
                    inbox = inbox,
                    fetchTrack = {
                        if (it == 1) {
                            withContext(NonCancellable) { late.await() }
                            error("offline")
                        }
                        PlayerTrack(it, "track", "", "audio.mp3", null)
                    },
                    openHome = { events += "home" },
                    openPlayer = { events += "paused ${it.id}" },
                    onFailure = { events += "error" },
                )
            inbox.open("https://islamsenegal.com/a/1")
            val old = launch { handler.handle(inbox.requests.value!!) }
            runCurrent()
            inbox.open("https://islamsenegal.com/a/2")
            handler.handle(inbox.requests.value!!)
            late.complete(Unit)
            old.join()
            assertEquals(listOf("paused 2"), events)
        }
}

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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CanonicalTrackLinksTest {
    @Test
    fun parsesCanonicalVariantsAndRetainsOriginalUrlAcrossRestoration() {
        for (url in listOf("https://islamsenegal.com/track/7", "https://islamsenegal.com/track/7/lecture?utm=1#player")) {
            assertEquals(LinkTarget.WebTrack(7, url), AppLinks.parse(url))
            val inbox = TrackLinkInbox()
            inbox.open(url)
            val restored = TrackLinkInbox()
            restored.restore(inbox.save())
            restored.openDeferred(99)
            assertEquals(LinkTarget.WebTrack(7, url), restored.requests.value?.target)
        }
        for (url in listOf(
            "https://www.islamsenegal.com/track/7/name",
            "https://islamsenegal.com/track/0/name",
            "https://islamsenegal.com/track/-7/name",
            "https://islamsenegal.com/track/9223372036854775808/name",
            "https://islamsenegal.com/track/7/name/embed",
            "https://islamsenegal.com/track/7/",
            "https://islamsenegal.com/track/%37/name",
        )) {
            assertNull(AppLinks.parse(url), url)
        }
    }

    @Test
    fun canonicalSuccessFetchesOnlyResolvedBackendId() =
        runTest {
            val inbox = TrackLinkInbox()
            val events = mutableListOf<String>()
            val handler =
                LinkRequestHandler(
                    inbox = inbox,
                    resolveWebTrack = {
                        assertEquals(7L, it)
                        4242
                    },
                    fetchTrack = {
                        events += "fetch $it"
                        track(it)
                    },
                    openHome = { events += "home" },
                    openPlaylist = { error("Unexpected Playlist navigation") },
                    openWrittenFatwa = { error("Unexpected written fatwa navigation") },
                    openPlayer = { events += "paused ${it.id}" },
                    onFailure = { events += "error" },
                    openWebsite = { error("Mapped track must not browse") },
                    dismissWebsite = { events += "dismiss" },
                )
            inbox.open("https://islamsenegal.com/track/7/lecture")
            handler.handle(inbox.requests.value!!)
            assertEquals(listOf("fetch 4242", "paused 4242", "dismiss"), events)
        }

    @Test
    fun lateResolutionCannotFetchOrBrowseOrShowFailureAfterNewHome() =
        runTest {
            for (result in listOf(Result.success(4242), Result.success(null), Result.failure<Int?>(IllegalStateException("offline")))) {
                val inbox = TrackLinkInbox()
                val late = CompletableDeferred<Result<Int?>>()
                val events = mutableListOf<String>()
                val handler =
                    LinkRequestHandler(
                        inbox = inbox,
                        resolveWebTrack = { withContext(NonCancellable) { late.await() }.getOrThrow() },
                        fetchTrack = {
                            events += "fetch"
                            track(it)
                        },
                        openHome = { events += "home" },
                        openPlaylist = { error("Unexpected Playlist navigation") },
                        openWrittenFatwa = { error("Unexpected written fatwa navigation") },
                        openPlayer = { events += "player" },
                        openWebsite = {
                            events += "browser"
                            true
                        },
                        onFailure = { events += "error" },
                        dismissWebsite = { events += "dismiss" },
                    )
                inbox.open("https://islamsenegal.com/track/7/lecture")
                val old = launch { handler.handle(inbox.requests.value!!) }
                runCurrent()
                inbox.open("https://islamsenegal.com/")
                handler.handle(inbox.requests.value!!)
                late.complete(result)
                old.join()
                assertEquals(listOf("home", "dismiss"), events)
            }
        }

    @Test
    fun lateResolvedTrackFetchCannotOverrideNewTrack() =
        runTest {
            for (succeeds in listOf(false, true)) {
                val inbox = TrackLinkInbox()
                val late = CompletableDeferred<Unit>()
                val events = mutableListOf<String>()
                val handler =
                    LinkRequestHandler(
                        inbox = inbox,
                        resolveWebTrack = { if (it == 7L) 4242 else 4343 },
                        fetchTrack = {
                            if (it == 4242) {
                                withContext(NonCancellable) { late.await() }
                                check(succeeds)
                            }
                            track(it)
                        },
                        openHome = {},
                        openPlaylist = { error("Unexpected Playlist navigation") },
                        openWrittenFatwa = { error("Unexpected written fatwa navigation") },
                        openPlayer = { events += "paused ${it.id}" },
                        onFailure = { events += "error" },
                        openWebsite = { error("Mapped track must not browse") },
                        dismissWebsite = { events += "dismiss" },
                    )
                inbox.open("https://islamsenegal.com/track/7/lecture")
                val old = launch { handler.handle(inbox.requests.value!!) }
                runCurrent()
                inbox.open("https://islamsenegal.com/track/8/new")
                handler.handle(inbox.requests.value!!)
                late.complete(Unit)
                old.join()
                assertEquals(listOf("paused 4343", "dismiss"), events)
            }
        }

    @Test
    fun webOnlyUsesBrowserWithoutChangingAudioAndBrowserFailureCanRetry() =
        runTest {
            val inbox = TrackLinkInbox()
            val url = "https://islamsenegal.com/track/7/web-only?utm=1"
            var browserAvailable = false
            var dismissals = 0
            var failed: TrackLinkInbox.Request? = null
            var audio = "existing audio"
            val viewed = mutableListOf<String>()
            val handler =
                LinkRequestHandler(
                    inbox = inbox,
                    resolveWebTrack = { null },
                    fetchTrack = { error("Unmapped web IDs must not reach backend") },
                    openHome = {},
                    openPlaylist = { error("Unexpected Playlist navigation") },
                    openWrittenFatwa = { error("Unexpected written fatwa navigation") },
                    openPlayer = { audio = "replaced" },
                    openWebsite = {
                        if (browserAvailable) viewed += it
                        browserAvailable
                    },
                    onFailure = { failed = it },
                    dismissWebsite = { dismissals++ },
                )
            inbox.open(url)
            handler.handle(inbox.requests.value!!)
            assertTrue(failed != null)
            assertEquals("existing audio", audio)
            assertEquals(0, dismissals)
            browserAvailable = true
            inbox.retry(failed!!)
            handler.handle(inbox.requests.value!!)
            assertEquals(listOf(url), viewed)
            assertEquals("existing audio", audio)
            assertEquals(0, dismissals)
        }

    @Test
    fun resolutionFailurePreservesAudioUntilSuccessfulRetry() =
        runTest {
            val inbox = TrackLinkInbox()
            var online = false
            var audio = "existing"
            var dismissals = 0
            var failed: TrackLinkInbox.Request? = null
            val handler =
                LinkRequestHandler(
                    inbox = inbox,
                    resolveWebTrack = {
                        check(online)
                        4242
                    },
                    fetchTrack = { track(it) },
                    openHome = {},
                    openPlaylist = { error("Unexpected Playlist navigation") },
                    openWrittenFatwa = { error("Unexpected written fatwa navigation") },
                    openPlayer = { audio = "paused ${it.id}" },
                    onFailure = { failed = it },
                    openWebsite = { error("Mapped track must not browse") },
                    dismissWebsite = { dismissals++ },
                )
            inbox.open("https://islamsenegal.com/track/7/lecture")
            handler.handle(inbox.requests.value!!)
            assertEquals("existing", audio)
            assertEquals(0, dismissals)
            online = true
            inbox.retry(failed!!)
            handler.handle(inbox.requests.value!!)
            assertEquals("paused 4242", audio)
            assertEquals(1, dismissals)
        }

    @Test
    fun unsupportedBrowserNavigationSupersedesPendingAppLoadAndDeferredRecovery() =
        runTest {
            val inbox = TrackLinkInbox()
            val late = CompletableDeferred<Unit>()
            var audio = "existing"
            var dismissals = 0
            val handler =
                LinkRequestHandler(
                    inbox = inbox,
                    resolveWebTrack = { 4242 },
                    fetchTrack = {
                        withContext(NonCancellable) { late.await() }
                        track(it)
                    },
                    openHome = {},
                    openPlaylist = { error("Unexpected Playlist navigation") },
                    openWrittenFatwa = { error("Unexpected written fatwa navigation") },
                    openPlayer = { audio = "replaced" },
                    onFailure = { audio = "error" },
                    openWebsite = { error("Mapped track must not browse") },
                    dismissWebsite = { dismissals++ },
                )
            inbox.open("https://islamsenegal.com/track/7/title")
            val old = launch { handler.handle(inbox.requests.value!!) }
            runCurrent()
            inbox.cancelForBrowser()
            inbox.openDeferred(99)
            late.complete(Unit)
            old.join()
            assertEquals("existing", audio)
            assertEquals(0, dismissals)
            assertNull(inbox.requests.value)
        }

    @Test
    fun failingPlayerCommitKeepsCurrentWebsiteVisible() =
        runTest {
            val inbox = TrackLinkInbox()
            val events = mutableListOf<String>()
            val handler =
                LinkRequestHandler(
                    inbox = inbox,
                    fetchTrack = { track(it) },
                    resolveWebTrack = { 4242 },
                    openHome = { events += "home" },
                    openPlaylist = { error("Unexpected Playlist navigation") },
                    openWrittenFatwa = { error("Unexpected written fatwa navigation") },
                    openPlayer = {
                        events += "player failed"
                        error("player unavailable")
                    },
                    openWebsite = {
                        events += "browser"
                        true
                    },
                    dismissWebsite = { events += "dismiss" },
                    onFailure = { events += "retry" },
                )
            inbox.open("https://islamsenegal.com/track/7/title")
            handler.handle(inbox.requests.value!!)
            assertEquals(listOf("player failed", "retry"), events)
        }

    private fun track(id: Int) = PlayerTrack(id, "track", "", "audio.mp3", null)
}

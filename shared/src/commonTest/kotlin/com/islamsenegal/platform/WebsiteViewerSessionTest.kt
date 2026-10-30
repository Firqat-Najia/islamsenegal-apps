package com.islamsenegal.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class WebsiteViewerSessionTest {
    @Test
    fun replacementCoalescesWhileDismissingAndPresentsOnlyLatestViewer() {
        val events = mutableListOf<String>()
        val callbacks = ArrayDeque<() -> Unit>()
        val session =
            WebsiteViewerSession<String>(
                create = { it },
                present = { events += "present $it" },
                dismiss = { viewer, completed ->
                    events += "dismiss $viewer"
                    callbacks.add(completed)
                },
            )
        session.open("A")
        session.open("B")
        session.open("C")
        assertEquals(listOf("present A", "dismiss A"), events)
        callbacks.removeFirst()()
        assertEquals(listOf("present A", "dismiss A", "present C"), events)
        session.dismiss()
        assertEquals("dismiss C", events.last())
    }

    @Test
    fun successfulAppDestinationInvalidatesPendingBrowserReplacement() {
        val events = mutableListOf<String>()
        val callbacks = ArrayDeque<() -> Unit>()
        val session =
            WebsiteViewerSession<String>(
                create = { it },
                present = { events += "present $it" },
                dismiss = { viewer, completed ->
                    events += "dismiss $viewer"
                    callbacks.add(completed)
                },
            )
        session.open("A")
        session.open("B")
        session.dismiss()
        callbacks.removeFirst()()
        assertEquals(listOf("present A", "dismiss A"), events)
    }

    @Test
    fun failedCreationPreservesPreviouslyOwnedViewer() {
        val events = mutableListOf<String>()
        val session =
            WebsiteViewerSession<String>(
                create = { if (it == "unavailable") null else it },
                present = { events += "present $it" },
                dismiss = { viewer, completed ->
                    events += "dismiss $viewer"
                    completed()
                },
            )
        session.open("A")
        assertFalse(session.open("unavailable"))
        assertEquals(listOf("present A"), events)
        session.dismiss()
        assertEquals(listOf("present A", "dismiss A"), events)
    }

    @Test
    fun newerFailedOpenInvalidatesOlderPendingPresentation() {
        val events = mutableListOf<String>()
        val callbacks = ArrayDeque<() -> Unit>()
        val session =
            WebsiteViewerSession<String>(
                create = { if (it == "unavailable") null else it },
                present = { events += "present $it" },
                dismiss = { viewer, completed ->
                    events += "dismiss $viewer"
                    callbacks.add(completed)
                },
            )
        session.open("A")
        session.open("B")
        assertFalse(session.open("unavailable"))
        callbacks.removeFirst()()
        assertEquals(listOf("present A", "dismiss A"), events)
    }
}

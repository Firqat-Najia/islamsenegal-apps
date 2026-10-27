package com.islamsenegal.links

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

// Keep cold-start links until Compose is ready, including across onboarding and activity recreation.
object IncomingTrackLinks : TrackLinkInbox()

open class TrackLinkInbox {
    data class Request(
        val trackId: Int,
        val sequence: Long,
    )

    private val pending = MutableStateFlow<Request?>(null)
    val requests = pending.asStateFlow()
    private var sequence = 0L
    private var receivedDirectLink = false

    fun open(value: String): Boolean {
        val id = TrackLinks.parse(value) ?: return false
        receivedDirectLink = true
        pending.value = Request(id, ++sequence)
        return true
    }

    fun openDeferred(trackId: Int) {
        if (!receivedDirectLink && trackId > 0) pending.value = Request(trackId, ++sequence)
    }

    fun complete(request: Request) {
        pending.compareAndSet(request, null)
    }
}

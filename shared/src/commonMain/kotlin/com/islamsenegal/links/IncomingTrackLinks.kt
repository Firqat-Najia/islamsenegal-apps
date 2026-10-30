package com.islamsenegal.links

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

// Platform callbacks and UI consumption run on the main thread.
object IncomingTrackLinks : TrackLinkInbox()

open class TrackLinkInbox {
    data class Request(
        val target: LinkTarget,
        val sequence: Long,
    )

    data class SavedState(
        val pendingUrl: String?,
        val receivedDirectLink: Boolean,
    )

    private val pending = MutableStateFlow<Request?>(null)
    val requests = pending.asStateFlow()
    private var sequence = 0L
    private var receivedDirectLink = false

    fun open(value: String): Boolean {
        val target = AppLinks.parse(value) ?: return false
        receivedDirectLink = true
        pending.value = Request(target, ++sequence)
        return true
    }

    fun openDeferred(trackId: Int) {
        if (!receivedDirectLink && trackId > 0) pending.value = Request(LinkTarget.BackendTrack(trackId), ++sequence)
    }

    fun save(): SavedState = SavedState(pending.value?.target?.let(AppLinks::url), receivedDirectLink)

    fun restore(state: SavedState) {
        // The singleton already survives activity recreation; only restore into a fresh process.
        if (sequence != 0L || receivedDirectLink) return
        receivedDirectLink = state.receivedDirectLink
        state.pendingUrl?.let(AppLinks::parse)?.let { pending.value = Request(it, ++sequence) }
    }

    fun isCurrent(request: Request): Boolean = pending.value == request

    fun cancelForBrowser() {
        ++sequence
        pending.value = null
    }

    fun retry(request: Request) {
        if (sequence == request.sequence && pending.value == null) {
            pending.value = Request(request.target, ++sequence)
        }
    }

    fun complete(request: Request) {
        pending.compareAndSet(request, null)
    }
}

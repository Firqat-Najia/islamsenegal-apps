package com.islamsenegal.platform

// Own only our viewer. Coalesce replacement requests while its dismissal is in flight.
internal class WebsiteViewerSession<Viewer>(
    private val create: (String) -> Viewer?,
    private val present: (Viewer) -> Unit,
    private val dismiss: (Viewer, () -> Unit) -> Unit,
) {
    private data class Pending<Viewer>(
        val generation: Long,
        val viewer: Viewer,
    )

    private var generation = 0L
    private var owned: Viewer? = null
    private var pending: Pending<Viewer>? = null
    private var dismissing = false

    fun open(url: String): Boolean {
        val request = ++generation
        pending = null
        val viewer = create(url) ?: return false
        pending = Pending(request, viewer)
        val previous = owned
        if (previous != null) {
            beginDismiss(previous)
        } else if (!dismissing) {
            presentPending()
        }
        return true
    }

    fun dismiss() {
        ++generation
        pending = null
        owned?.let(::beginDismiss)
    }

    private fun beginDismiss(viewer: Viewer) {
        owned = null
        dismissing = true
        dismiss(viewer) {
            dismissing = false
            presentPending()
        }
    }

    private fun presentPending() {
        val next = pending ?: return
        if (next.generation != generation) return
        pending = null
        owned = next.viewer
        present(next.viewer)
    }
}

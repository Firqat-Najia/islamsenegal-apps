package com.islamsenegal.links

import com.islamsenegal.player.PlayerTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class LinkRequestHandler(
    private val inbox: TrackLinkInbox,
    private val fetchTrack: suspend (Int) -> PlayerTrack,
    private val openHome: () -> Unit,
    private val openPlayer: (PlayerTrack) -> Unit,
    private val onFailure: (TrackLinkInbox.Request) -> Unit,
) {
    suspend fun handle(request: TrackLinkInbox.Request) {
        try {
            when (val target = request.target) {
                LinkTarget.Home -> commit(request, openHome)
                is LinkTarget.BackendTrack -> {
                    val track = fetchTrack(target.id)
                    require(track.audioUrl.isNotBlank())
                    commit(request) { openPlayer(track) }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            commit(request) { onFailure(request) }
        }
        inbox.complete(request)
    }

    // No suspension between checking ownership and changing navigation/player state.
    private suspend fun commit(
        request: TrackLinkInbox.Request,
        action: () -> Unit,
    ) {
        currentCoroutineContext().ensureActive()
        if (inbox.isCurrent(request)) action()
    }
}

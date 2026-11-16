package com.islamsenegal.links

import com.islamsenegal.player.PlayerTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class LinkRequestHandler(
    private val inbox: TrackLinkInbox,
    private val fetchTrack: suspend (Int) -> PlayerTrack,
    private val openHome: () -> Unit,
    private val openPlaylist: (Int) -> Unit,
    private val openWrittenFatwa: (Int) -> Unit,
    private val openPlayer: (PlayerTrack) -> Unit,
    private val onFailure: (TrackLinkInbox.Request) -> Unit,
    private val resolveWebTrack: suspend (Long) -> Int?,
    private val openWebsite: (String) -> Boolean,
    private val dismissWebsite: () -> Unit,
) {
    suspend fun handle(request: TrackLinkInbox.Request) {
        try {
            when (val target = request.target) {
                LinkTarget.Home ->
                    commit(request) {
                        openHome()
                        dismissWebsite()
                    }
                is LinkTarget.Playlist ->
                    commit(request) {
                        openPlaylist(target.id)
                        dismissWebsite()
                    }
                is LinkTarget.WrittenFatwa ->
                    commit(request) {
                        openWrittenFatwa(target.id)
                        dismissWebsite()
                    }
                is LinkTarget.BackendTrack -> {
                    loadTrack(request, target.id)
                }
                is LinkTarget.WebTrack -> {
                    val backendId = resolveWebTrack(target.id)
                    currentCoroutineContext().ensureActive()
                    if (!inbox.isCurrent(request)) return
                    if (backendId == null) {
                        commit(request) { check(openWebsite(target.url)) }
                    } else {
                        loadTrack(request, backendId)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            commit(request) { onFailure(request) }
        }
        inbox.complete(request)
    }

    private suspend fun loadTrack(
        request: TrackLinkInbox.Request,
        backendId: Int,
    ) {
        val track = fetchTrack(backendId)
        require(track.audioUrl.isNotBlank())
        commit(request) {
            openPlayer(track)
            dismissWebsite()
        }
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

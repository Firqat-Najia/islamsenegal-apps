package com.islamsenegal.desktop.player

import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.RepeatMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.nio.file.Path

internal class MacNowPlaying private constructor(
    private val player: AudioPlayerController,
) {
    fun observe(scope: CoroutineScope) =
        scope.launch {
            var registered = false
            var last: State? = null
            try {
                player.playbackEvents.collect { sample ->
                    if (sample.track != player.currentTrack.value) return@collect
                    if (!registered) {
                        if (!sample.playing) return@collect
                        register()
                        registered = true
                    }
                    val index = player.currentIndex.value
                    val repeats = player.repeatMode.value == RepeatMode.ALL
                    val state =
                        State(
                            sample.occurrence,
                            sample.track,
                            sample.durationMs,
                            if (sample.playing) sample.speed.toDouble() else 0.0,
                            index > 0 || sample.positionMs > 3_000 || repeats,
                            index < player.queue.value.lastIndex || repeats,
                        )
                    if (state != last || sample.discontinuity || sample.completed) {
                        publish(
                            state.track.title,
                            state.track.artist,
                            sample.positionMs / 1000.0,
                            state.durationMs / 1000.0,
                            state.rate,
                            state.canPrevious,
                            state.canNext,
                        )
                        last = state
                    }
                }
            } finally {
                if (registered) unregister()
            }
        }

    @Suppress("unused") // Invoked by the MediaPlayer bridge.
    private fun onRemoteCommand(
        command: Int,
        positionSeconds: Double,
    ) {
        when (command) {
            0 -> player.play()
            1 -> player.pause()
            2 -> player.togglePlayPause()
            3 -> player.skipToPrevious()
            4 -> player.skipToNext()
            5 -> player.seekTo((positionSeconds * 1000).toLong())
        }
    }

    private external fun register()

    private external fun publish(
        title: String,
        artist: String,
        position: Double,
        duration: Double,
        rate: Double,
        canPrevious: Boolean,
        canNext: Boolean,
    )

    private external fun unregister()

    private data class State(
        val occurrence: Long,
        val track: PlayerTrack,
        val durationMs: Long,
        val rate: Double,
        val canPrevious: Boolean,
        val canNext: Boolean,
    )

    companion object {
        fun open(player: AudioPlayerController): MacNowPlaying? {
            if (!System.getProperty("os.name").startsWith("Mac")) return null
            val resources = System.getProperty("compose.application.resources.dir") ?: return null
            val library = Path.of(resources, "libislam-senegal-now-playing.dylib").toAbsolutePath()
            return try {
                System.load(library.toString())
                MacNowPlaying(player)
            } catch (error: UnsatisfiedLinkError) {
                System.getLogger(MacNowPlaying::class.java.name).log(System.Logger.Level.WARNING, "Could not load macOS Now Playing", error)
                null
            }
        }
    }
}

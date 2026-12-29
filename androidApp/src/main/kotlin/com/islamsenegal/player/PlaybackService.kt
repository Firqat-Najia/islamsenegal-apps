package com.islamsenegal.player

import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.islamsenegal.app.R
import org.koin.android.ext.android.inject

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private val playerController: AudioPlayerController by inject()

    override fun onCreate() {
        super.onCreate()
        val androidController = playerController as AndroidAudioPlayerController
        val seekBack = SessionCommand(SEEK_BACK_30, Bundle.EMPTY)
        val seekForward = SessionCommand(SEEK_FORWARD_30, Bundle.EMPTY)
        mediaSession =
            MediaSession
                .Builder(this, androidController.exoPlayer)
                .setCallback(SeekCallback(androidController, seekBack, seekForward))
                .setCustomLayout(
                    ImmutableList.of(
                        seekButton(CommandButton.ICON_SKIP_BACK_30, seekBack, R.string.seek_back_30),
                        seekButton(CommandButton.ICON_SKIP_FORWARD_30, seekForward, R.string.seek_forward_30),
                    ),
                ).build()
                .also { addSession(it) }
    }

    private fun seekButton(
        icon: Int,
        command: SessionCommand,
        name: Int,
    ) = CommandButton
        .Builder(icon)
        .setSessionCommand(command)
        .setDisplayName(getString(name))
        .build()

    private class SeekCallback(
        private val player: AudioPlayerController,
        private val seekBack: SessionCommand,
        private val seekForward: SessionCommand,
    ) : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            // Trusted: this app, the system (notification, lock screen, Bluetooth, media keys) and
            // apps the user gave notification access, such as a watch companion.
            if (!controller.isTrusted) return MediaSession.ConnectionResult.reject()
            return MediaSession.ConnectionResult
                .AcceptedResultBuilder(session)
                .setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(seekBack)
                        .add(seekForward)
                        .build(),
                ).setAvailablePlayerCommands(
                    // The app fills the queue itself, from its catalogue and downloads.
                    MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
                        .buildUpon()
                        .removeAll(Player.COMMAND_SET_MEDIA_ITEM, Player.COMMAND_CHANGE_MEDIA_ITEMS)
                        .build(),
                ).build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                SEEK_BACK_30 -> player.seekBack()
                SEEK_FORWARD_30 -> player.seekForward()
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private companion object {
        const val SEEK_BACK_30 = "SEEK_BACK_30"
        const val SEEK_FORWARD_30 = "SEEK_FORWARD_30"
    }
}

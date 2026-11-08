package com.islamsenegal.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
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
        ensureForeground()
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
        ): MediaSession.ConnectionResult =
            MediaSession.ConnectionResult
                .AcceptedResultBuilder(session)
                .setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(seekBack)
                        .add(seekForward)
                        .build(),
                ).build()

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

    private fun ensureForeground() {
        val channelId = "playback_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(
                    channelId,
                    getString(R.string.playback_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
        val notification =
            NotificationCompat
                .Builder(this, channelId)
                .setContentTitle(getString(R.string.app_name))
                .setSmallIcon(androidx.media3.session.R.drawable.media3_notification_small_icon)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                1,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(1, notification)
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        ensureForeground()
        return super.onStartCommand(intent, flags, startId)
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

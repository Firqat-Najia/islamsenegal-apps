package com.islamsenegal.player

import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.islamsenegal.player.AndroidAudioPlayerController
import com.islamsenegal.player.AudioPlayerController
import org.koin.android.ext.android.inject

class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private val playerController: AudioPlayerController by inject()

    override fun onCreate() {
        super.onCreate()
        val androidController = playerController as AndroidAudioPlayerController
        mediaSession = MediaSession.Builder(this, androidController.exoPlayer)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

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
}

package com.islamsenegal

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import com.islamsenegal.links.IncomingTrackLinks
import com.islamsenegal.links.TrackLinks

class DeferredTrackLink(
    context: Context,
) {
    private val preferences = context.getSharedPreferences("deep_links", Context.MODE_PRIVATE)
    private val client = InstallReferrerClient.newBuilder(context).build()
    private val handler = Handler(Looper.getMainLooper())
    private var closed = false
    private val timeout = Runnable { close() }

    fun read() {
        if (preferences.getBoolean("referrer_read", false)) return
        handler.postDelayed(timeout, 10_000)
        try {
            client.startConnection(
                object : InstallReferrerStateListener {
                    override fun onInstallReferrerSetupFinished(responseCode: Int) {
                        handler.post {
                            if (closed) return@post
                            try {
                                when (responseCode) {
                                    InstallReferrerClient.InstallReferrerResponse.OK -> {
                                        val id = TrackLinks.parseReferrer(client.installReferrer.installReferrer)
                                        preferences.edit().putBoolean("referrer_read", true).apply()
                                        id?.let(IncomingTrackLinks::openDeferred)
                                    }
                                    InstallReferrerClient.InstallReferrerResponse.FEATURE_NOT_SUPPORTED ->
                                        preferences.edit().putBoolean("referrer_read", true).apply()
                                }
                            } catch (_: android.os.RemoteException) {
                                // Retry on the next launch if Play disconnected during the read.
                            } finally {
                                close()
                            }
                        }
                    }

                    override fun onInstallReferrerServiceDisconnected() {
                        handler.post { close() }
                    }
                },
            )
        } catch (_: SecurityException) {
            close()
        }
    }

    fun close() {
        if (!closed) {
            closed = true
            handler.removeCallbacks(timeout)
            client.endConnection()
        }
    }
}

package com.islamsenegal.player

import androidx.media3.common.MediaItem
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.source.ForwardingTimeline
import androidx.media3.exoplayer.source.MediaPeriod
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.WrappingMediaSource
import androidx.media3.exoplayer.upstream.Allocator

internal class ResumeMediaSourceFactory(
    private val delegate: MediaSource.Factory,
    private val resumePosition: (Int) -> Long,
) : MediaSource.Factory by delegate {
    override fun createMediaSource(mediaItem: MediaItem): MediaSource =
        object : WrappingMediaSource(delegate.createMediaSource(mediaItem)) {
            private val savedPositionMs by lazy {
                resumeStartPositionMs(started = false, mediaItem.mediaId, resumePosition)
            }

            @Volatile private var started = false

            override fun createPeriod(
                id: MediaSource.MediaPeriodId,
                allocator: Allocator,
                startPositionUs: Long,
            ): MediaPeriod {
                // A repeat reuses this source; its default must be zero before Media3 queues it again.
                started = true
                return super.createPeriod(id, allocator, startPositionUs)
            }

            private fun startingAtSavedPosition(timeline: Timeline): Timeline =
                object : ForwardingTimeline(timeline) {
                    override fun getWindow(
                        windowIndex: Int,
                        window: Window,
                        defaultPositionProjectionUs: Long,
                    ): Window =
                        super.getWindow(windowIndex, window, defaultPositionProjectionUs).apply {
                            // Set the decoding start without clipping or rebasing the track's timeline.
                            defaultPositionUs = resumeStartPositionMs(started, mediaItem.mediaId) { savedPositionMs } * 1000
                        }
                }

            override fun getInitialTimeline(): Timeline? = super.getInitialTimeline()?.let(::startingAtSavedPosition)

            override fun onChildSourceInfoRefreshed(newTimeline: Timeline) {
                refreshSourceInfo(startingAtSavedPosition(newTimeline))
            }
        }
}

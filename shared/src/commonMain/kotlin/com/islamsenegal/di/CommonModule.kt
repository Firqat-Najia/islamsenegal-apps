package com.islamsenegal.di

import co.touchlab.kermit.Logger
import com.islamsenegal.data.download.AudioDownloadManager
import com.islamsenegal.data.local.BrowsingCache
import com.islamsenegal.data.local.DatabaseDriverFactory
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.data.remote.createPlatformHttpClient
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.data.repository.PlaylistRepository
import com.islamsenegal.data.repository.PostRepository
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.data.repository.WrittenFatwaFavoriteRepository
import com.islamsenegal.data.repository.WrittenFatwaRepository
import com.islamsenegal.db.IslamSenegalDatabase
import com.islamsenegal.history.HistoryReplay
import com.islamsenegal.history.ListeningHistoryRecorder
import com.islamsenegal.history.ListeningHistoryRepository
import com.islamsenegal.history.ListeningPositionRecorder
import com.islamsenegal.links.TrackShareFormatter
import com.islamsenegal.links.WebTrackResolver
import com.islamsenegal.platform.FileStorage
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.AudioQualitySettings
import com.islamsenegal.player.toPlayerTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import org.koin.core.module.Module
import org.koin.dsl.module

val commonModule =
    module {
        single { createPlatformHttpClient() }
        single<IslamSenegalApi> { IslamSenegalApi(get(), getProperty("apiBaseUrl", IslamSenegalApi.DEFAULT_BASE_URL)) }
        single { get<DatabaseDriverFactory>().createDriver() }
        single { IslamSenegalDatabase(get()) }
        single { TrackShareFormatter(get()) }
        single { WebTrackResolver(get()) }
        single { AudioQualitySettings(get()) }
        single { BrowsingCache(get()) }
        single { TrackRepository(get(), get()) }
        single { PlaylistRepository(get(), get()) }
        single { PostRepository(get()) }
        single { FavoriteRepository(get()) }
        single { WrittenFatwaRepository(get()) }
        single { WrittenFatwaFavoriteRepository(get()) }
        single { ListeningHistoryRepository(get()) }
        single {
            val downloads = get<DownloadRepository>()
            val files = get<FileStorage>()
            val tracks = get<TrackRepository>()
            val player = get<AudioPlayerController>()
            HistoryReplay(
                getDownload = { withContext(Dispatchers.IO) { downloads.getDownloadedTrack(it) } },
                fileExists = files::fileExists,
                fetchTrack = { tracks.getTrack(it).toPlayerTrack() },
                loadTrack = { player.loadTrack(it) },
            )
        }
        single(createdAtStart = true) {
            val repository = get<ListeningHistoryRepository>()
            ListeningHistoryRecorder(
                record = { track, listenedAt ->
                    try {
                        withContext(Dispatchers.IO) { repository.record(track, listenedAt) }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Logger.e(error) { "Failed to record listening history" }
                    }
                },
                markCompleted = { trackId ->
                    try {
                        withContext(Dispatchers.IO) { repository.markCompleted(trackId) }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Logger.e(error) { "Failed to record listening completion" }
                    }
                },
            ).also {
                it.start(get<AudioPlayerController>().playbackEvents, CoroutineScope(Dispatchers.Main.immediate + SupervisorJob()))
            }
        }
        single(createdAtStart = true) {
            val repository = get<ListeningHistoryRepository>()
            val player = get<AudioPlayerController>()
            ListeningPositionRecorder(
                resumePosition = { trackId ->
                    try {
                        withContext(Dispatchers.IO) { repository.resumePosition(trackId) }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Logger.e(error) { "Failed to read playback position" }
                        0L
                    }
                },
                save = { sample ->
                    try {
                        withContext(Dispatchers.IO) {
                            repository.savePosition(sample.track.id, sample.positionMs, sample.durationMs)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Logger.e(error) { "Failed to save playback position" }
                    }
                },
                seekTo = player::seekTo,
            ).also {
                it.start(player.playbackEvents, CoroutineScope(Dispatchers.Main.immediate + SupervisorJob()))
            }
        }
        single { AudioDownloadManager(get(), get()) }
        single { DownloadRepository(get(), get(), get(), get()) }
    }

expect val platformModule: Module

package com.islamsenegal.di

import com.islamsenegal.data.local.DatabaseDriverFactory
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.history.ListeningHistoryRepository
import com.islamsenegal.platform.AdManager
import com.islamsenegal.platform.AnalyticsTracker
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.CrashReporter
import com.islamsenegal.platform.FileStorage
import com.islamsenegal.platform.ShareHandler
import com.islamsenegal.platform.StoreReview
import com.islamsenegal.platform.WebsiteViewer
import com.islamsenegal.player.AndroidAudioPlayerController
import com.islamsenegal.player.AudioPlayerController
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module =
    module {
        single { DatabaseDriverFactory(get()) }
        single<AudioPlayerController> {
            AndroidAudioPlayerController(
                get(),
                get(),
                get(),
                get(),
                get<DownloadRepository>()::getLocalFilePath,
                get<ListeningHistoryRepository>()::resumePosition,
                get<FileStorage>()::fileExists,
            )
        }
        single { AppPreferences(get()) }
        single { FileStorage(get()) }
        single { AnalyticsTracker(get()) }
        single { CrashReporter() }
        single { AdManager(get()) }
        single { ShareHandler(get()) }
        // Created at start so it sees the activity resume before anything asks for a review.
        single(createdAtStart = true) { StoreReview(get()) }
        single { WebsiteViewer(get()) }
    }

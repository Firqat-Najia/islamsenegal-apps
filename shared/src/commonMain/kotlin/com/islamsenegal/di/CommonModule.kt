package com.islamsenegal.di

import com.islamsenegal.data.download.AudioDownloadManager
import com.islamsenegal.data.local.DatabaseDriverFactory
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.data.remote.createPlatformHttpClient
import com.islamsenegal.data.repository.AuthorRepository
import com.islamsenegal.data.repository.CategoryRepository
import com.islamsenegal.data.repository.DownloadRepository
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.data.repository.PlaylistRepository
import com.islamsenegal.data.repository.PostRepository
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.db.IslamSenegalDatabase
import com.islamsenegal.links.TrackShareFormatter
import com.islamsenegal.links.WebTrackResolver
import com.islamsenegal.player.AudioQualitySettings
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
        single { TrackRepository(get()) }
        single { PlaylistRepository(get()) }
        single { PostRepository(get()) }
        single { FavoriteRepository(get()) }
        single { AuthorRepository(get()) }
        single { CategoryRepository(get()) }
        single { AudioDownloadManager(get(), get()) }
        single { DownloadRepository(get(), get(), get(), get()) }
    }

expect val platformModule: Module

package com.islamsenegal.di

import com.islamsenegal.data.local.DatabaseDriverFactory
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.data.remote.createPlatformHttpClient
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.data.repository.PlaylistRepository
import com.islamsenegal.data.repository.PostRepository
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.db.IslamSenegalDatabase
import org.koin.core.module.Module
import org.koin.dsl.module

val commonModule = module {
    single { createPlatformHttpClient() }
    single { IslamSenegalApi(get()) }
    single { get<DatabaseDriverFactory>().createDriver() }
    single { IslamSenegalDatabase(get()) }
    single { TrackRepository(get()) }
    single { PlaylistRepository(get()) }
    single { PostRepository(get()) }
    single { FavoriteRepository(get()) }
}

expect val platformModule: Module

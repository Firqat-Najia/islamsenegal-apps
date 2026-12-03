package com.islamsenegal.di

import com.islamsenegal.data.local.DatabaseDriverFactory
import com.islamsenegal.platform.AdManager
import com.islamsenegal.platform.AnalyticsTracker
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.CrashReporter
import com.islamsenegal.platform.FileStorage
import com.islamsenegal.platform.ShareHandler
import com.islamsenegal.platform.StoreReview
import com.islamsenegal.platform.WebsiteViewer
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module =
    module {
        single { DatabaseDriverFactory() }
        single { AppPreferences() }
        single { FileStorage() }
        single { AnalyticsTracker() }
        single { CrashReporter() }
        single { AdManager() }
        single { ShareHandler() }
        single { StoreReview() }
        single { WebsiteViewer() }
    }

package com.islamsenegal

import android.app.Application
import com.islamsenegal.di.initKoin
import com.islamsenegal.ui.app.viewModelModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class MainApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initKoin(
            additionalModules = listOf(viewModelModule)
        ) {
            androidLogger()
            androidContext(this@MainApplication)
        }
    }
}

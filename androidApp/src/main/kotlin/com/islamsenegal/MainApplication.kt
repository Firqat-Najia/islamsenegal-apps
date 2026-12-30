package com.islamsenegal

import android.app.Application
import co.touchlab.kermit.Logger
import com.google.firebase.messaging.FirebaseMessaging
import com.islamsenegal.app.BuildConfig
import com.islamsenegal.data.models.allowPlainHttpFixture
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.di.initKoin
import com.islamsenegal.ui.app.viewModelModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class MainApplication :
    Application(),
    KoinComponent {
    private val api: IslamSenegalApi by inject()

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) allowPlainHttpFixture()
        initKoin(
            additionalModules = listOf(viewModelModule),
        ) {
            androidLogger()
            androidContext(this@MainApplication)
            BuildConfig.API_BASE_URL.takeIf(String::isNotEmpty)?.let { properties(mapOf("apiBaseUrl" to it)) }
        }
        registerFcmToken()
    }

    private fun registerFcmToken() {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    api.registerNotificationToken(token, "android")
                } catch (e: Exception) {
                    Logger.e("FCM", e) { "Failed to register notification token" }
                }
            }
        }
    }
}

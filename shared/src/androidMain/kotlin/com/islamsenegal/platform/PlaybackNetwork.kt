package com.islamsenegal.platform

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

fun playbackNetworkType(context: Context): String {
    val manager = context.getSystemService(ConnectivityManager::class.java) ?: return "unknown"
    val network = manager.activeNetwork ?: return "offline"
    val capabilities = manager.getNetworkCapabilities(network) ?: return "unknown"
    return when {
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
        else -> "other"
    }
}

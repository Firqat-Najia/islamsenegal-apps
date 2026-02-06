package com.islamsenegal.data.remote

import io.ktor.client.HttpClient

expect fun createPlatformHttpClient(): HttpClient

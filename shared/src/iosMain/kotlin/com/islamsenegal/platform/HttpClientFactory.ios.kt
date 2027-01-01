package com.islamsenegal.data.remote

import com.islamsenegal.util.AppException
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.darwin.DarwinHttpRequestException
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.KotlinxSerializationConverter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

actual fun createPlatformHttpClient(): HttpClient {
    val jsonConfig =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
            prettyPrint = false
        }
    return HttpClient(Darwin) {
        HttpResponseValidator {
            handleResponseExceptionWithRequest { error, _ ->
                if (error is DarwinHttpRequestException) throw AppException.NetworkException(error.message)
            }
        }
        install(ContentNegotiation) {
            json(jsonConfig)
            register(ContentType.Text.Html, KotlinxSerializationConverter(jsonConfig))
        }
        install(Logging) {
            level = LogLevel.HEADERS
        }
    }
}

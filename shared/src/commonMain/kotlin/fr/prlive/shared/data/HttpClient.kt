package fr.prlive.shared.data

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** HTTP client shared by all city providers. */
internal fun defaultHttpClient(): HttpClient = HttpClient { prliveDefaults() }

/** Lenient JSON, 15 s timeout, and an exception for every non-2xx response. */
internal fun HttpClientConfig<*>.prliveDefaults() {
    expectSuccess = true
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
            explicitNulls = false
        })
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 15_000
        connectTimeoutMillis = 10_000
    }
    defaultRequest {
        headers.append("Accept", "application/json")
    }
}

/** True when a data source refused a request because its request limit is reached (HTTP 429). */
fun Throwable.isSourceLimitReached(): Boolean =
    generateSequence(this) { it.cause }.any { it is ResponseException && it.response.status == HttpStatusCode.TooManyRequests }

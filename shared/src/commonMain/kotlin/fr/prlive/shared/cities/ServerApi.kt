package fr.prlive.shared.cities

import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/** The self-hosted P+R Live server, which forwards the data sources that need credentials (see server/README.md). */
internal class ServerApi(private val client: HttpClient, private val baseUrl: String) {
    suspend fun get(path: String): JsonElement = client.getJson("$baseUrl$path")

    /** POST with a JSON body; [timeoutMs] overrides the client's request timeout. */
    suspend fun post(path: String, body: JsonElement, timeoutMs: Long? = null): JsonElement =
        Json.parseToJsonElement(
            client.post("$baseUrl$path") {
                setBody(TextContent(body.toString(), ContentType.Application.Json))
                if (timeoutMs != null) timeout { requestTimeoutMillis = timeoutMs; socketTimeoutMillis = timeoutMs }
            }.bodyAsText(),
        )
}

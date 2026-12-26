package io.github.ezio4518.questline.core.sync

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private const val TIMEOUT_MS = 20_000L

/** @property key the publishable one. It is in every copy of the app, so it opens nothing by itself. */
data class Backend(val url: String, val key: String)

/** The server said no. [code] is its name for the reason, when it gave one. */
internal class RefusedException(val status: Int, val code: String?) :
    Exception("The server answered $status ${code.orEmpty()}")

/** Sends one request to Supabase. Being offline is a [SyncException], a no is a [RefusedException]. */
class Supabase(private val backend: Backend, client: HttpClient = HttpClient()) {
    private val client = client.config {
        expectSuccess = false
        install(HttpTimeout) {
            requestTimeoutMillis = TIMEOUT_MS
            connectTimeoutMillis = TIMEOUT_MS
        }
    }

    internal suspend fun get(path: String, token: String): JsonElement =
        send(HttpMethod.Get, path, token, body = null)

    internal suspend fun post(path: String, token: String?, body: JsonObject): JsonElement =
        send(HttpMethod.Post, path, token, body)

    private suspend fun send(
        method: HttpMethod,
        path: String,
        token: String?,
        body: JsonObject?
    ): JsonElement {
        val (status, text) = answer(method, path, token, body)
        val answer = text.toJson()
        if (!status.isSuccess()) throw RefusedException(status.value, answer?.errorCode)
        return answer ?: throw SyncException(SyncProblem.OTHER)
    }

    private suspend fun answer(
        method: HttpMethod,
        path: String,
        token: String?,
        body: JsonObject?
    ): Pair<HttpStatusCode, String> = try {
        val response = client.request("${backend.url}/$path") {
            this.method = method
            header("apikey", backend.key)
            token?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            body?.let {
                contentType(ContentType.Application.Json)
                setBody(it.toString())
            }
        }
        response.status to response.bodyAsText()
    } catch (e: IOException) {
        throw SyncException(SyncProblem.OFFLINE, e)
    }
}

/** Null for a page in HTML, which a proxy on the way can send. */
private fun String.toJson(): JsonElement? = try {
    if (isBlank()) JsonNull else Json.parseToJsonElement(this)
} catch (_: SerializationException) {
    null
}

/** The login service calls it `error_code`, and the database `code`. */
private val JsonElement.errorCode: String?
    get() = (this as? JsonObject)?.let { it["error_code"] ?: it["code"] }
        ?.let { (it as? JsonPrimitive)?.contentOrNull }

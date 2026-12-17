package com.archieapps.maratona.core.net

import com.archieapps.maratona.core.session.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

const val MARATONA_URL = "https://maratona.app"

val MaratonaJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
    isLenient = true
}

class SessionExpired : Exception("Sua sessão do Maratona expirou. Entre de novo.")

class MaratonaException(val code: String?, message: String) : Exception(message)

class TrpcClient(private val http: OkHttpClient, private val session: SessionStore) {
    suspend fun query(procedure: String, input: JsonElement? = null): JsonElement {
        val url = "$MARATONA_URL/api/trpc/$procedure".toHttpUrl().newBuilder().apply {
            if (input != null) addQueryParameter("input", envelope(input).toString())
        }.build()
        return execute(Request.Builder().url(url).get())
    }

    suspend fun mutation(procedure: String, input: JsonElement = JsonNull, dates: List<String> = emptyList()): JsonElement {
        val payload = if (input is JsonNull) "{}" else envelope(input, dates).toString()
        return execute(Request.Builder().url("$MARATONA_URL/api/trpc/$procedure").post(payload.toRequestBody(JSON_TYPE)))
    }

    suspend fun <T> query(procedure: String, input: JsonElement?, strategy: DeserializationStrategy<T>): T =
        decode(query(procedure, input), strategy)

    suspend fun <T> mutation(procedure: String, input: JsonElement, strategy: DeserializationStrategy<T>): T =
        decode(mutation(procedure, input), strategy)

    private fun <T> decode(element: JsonElement, strategy: DeserializationStrategy<T>): T =
        runCatching { MaratonaJson.decodeFromJsonElement(strategy, element) }
            .getOrElse { throw MaratonaException("PARSE", "Resposta do Maratona em formato inesperado.") }

    private fun envelope(input: JsonElement, dates: List<String> = emptyList()) = buildJsonObject {
        put("json", input)
        val present = dates.filter { path -> pathExists(input, path) }
        if (present.isNotEmpty()) {
            put("meta", buildJsonObject {
                put("values", buildJsonObject {
                    present.forEach { path -> put(path, JsonArray(listOf(JsonPrimitive("Date")))) }
                })
            })
        }
    }

    private fun pathExists(input: JsonElement, path: String): Boolean {
        var node: JsonElement? = input
        path.split('.').forEach { key -> node = (node as? JsonObject)?.get(key) }
        return node != null && node !is JsonNull
    }

    private suspend fun execute(builder: Request.Builder): JsonElement {
        val cookie = session.cookie() ?: throw SessionExpired()
        val request = builder
            .header("Cookie", cookie)
            .header("Accept", "application/json")
            .header("x-trpc-source", "nextjs-react")
            .build()
        val (status, text) = withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { it.code to it.body?.string().orEmpty() }
        }
        return parse(status, text) { session.clear() }
    }

    companion object {
        private val JSON_TYPE = "application/json".toMediaType()

        suspend fun parse(status: Int, text: String, onUnauthorized: suspend () -> Unit): JsonElement {
            val root = runCatching { MaratonaJson.parseToJsonElement(text) }.getOrNull()
                .let { if (it is JsonArray) it.firstOrNull() else it } as? JsonObject
            if (root == null) {
                if (status == 401) {
                    onUnauthorized()
                    throw SessionExpired()
                }
                throw MaratonaException(null, "O Maratona não respondeu como esperado (HTTP $status).")
            }
            root["error"]?.let { error ->
                val detail = (error as? JsonObject)?.let { (it["json"] as? JsonObject) ?: it }
                val data = detail?.get("data") as? JsonObject
                val code = (data?.get("code") as? JsonPrimitive)?.contentOrNull
                if (code == "UNAUTHORIZED" || status == 401) {
                    onUnauthorized()
                    throw SessionExpired()
                }
                throw MaratonaException(code, friendly(code, (detail?.get("message") as? JsonPrimitive)?.contentOrNull, status))
            }
            val data = (root["result"] as? JsonObject)?.get("data") ?: return JsonNull
            return (data as? JsonObject)?.get("json") ?: data
        }

        private fun friendly(code: String?, message: String?, status: Int): String = when (code) {
            "TOO_MANY_REQUESTS" -> "Muitas ações seguidas. Espere um pouco e tente de novo."
            "NOT_FOUND" -> "Não encontrado no Maratona."
            "FORBIDDEN" -> "Você não tem permissão para isso."
            "PAYLOAD_TOO_LARGE" -> "Isso passa do limite permitido para o seu perfil."
            "BAD_REQUEST" -> message?.takeIf { it.isNotBlank() && it != "Entre em contato conosco" }
                ?: "O Maratona recusou o pedido."
            else -> message?.takeIf { it.isNotBlank() } ?: "Erro do Maratona (HTTP $status)."
        }
    }
}

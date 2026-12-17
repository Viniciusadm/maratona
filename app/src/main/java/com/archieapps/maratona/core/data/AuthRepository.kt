package com.archieapps.maratona.core.data

import com.archieapps.maratona.core.net.MARATONA_URL
import com.archieapps.maratona.core.net.MaratonaJson
import com.archieapps.maratona.core.session.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import okhttp3.OkHttpClient
import okhttp3.Request

class AuthRepository(
    private val http: OkHttpClient,
    private val session: SessionStore,
    private val reading: ReadingRepository,
) {

    suspend fun signInWithCookie(raw: String): Boolean {
        val cookie = normalize(raw) ?: return false
        if (!isValid(cookie)) return false
        session.save(cookie)
        val me = runCatching { reading.me() }.getOrNull()
        session.saveProfile(me?.perfil?.nomePublico ?: me?.nomePublico, me?.perfil?.perfilId ?: me?.perfil?.id)
        return true
    }



    suspend fun signOut() = session.clear()

    suspend fun profileId(): String {
        session.session.first().profileId?.let { return it }
        val me = reading.me() ?: throw IllegalStateException("Não encontrei seu perfil no Maratona.")
        val profile = me.perfil
        val id = profile?.perfilId ?: profile?.id ?: throw IllegalStateException("Não encontrei seu perfil no Maratona.")
        session.saveProfile(profile?.nomePublico ?: me.nomePublico, id)
        return id
    }

    private suspend fun isValid(cookie: String): Boolean = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$MARATONA_URL/api/auth/session")
            .header("Cookie", cookie)
            .header("Accept", "application/json")
            .build()
        runCatching {
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val body = MaratonaJson.parseToJsonElement(response.body?.string().orEmpty())
                body is JsonObject && body["user"] is JsonObject
            }
        }.getOrDefault(false)
    }

    companion object {
        const val SESSION_COOKIE = "__Secure-authjs.session-token"

        fun normalize(raw: String): String? {
            val text = raw.trim().trim('"', '\'')
            if (text.isEmpty()) return null
            val parts = text.split(';').map { it.trim() }.filter { it.isNotEmpty() }
            parts.firstOrNull { it.startsWith("$SESSION_COOKIE=") }?.let { return it }
            if (text.contains('=')) return text
            return "$SESSION_COOKIE=$text"
        }
    }
}

package com.archieapps.maratona.core.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore("session")

data class Session(val cookie: String?, val name: String?, val profileId: String?) {
    val signedIn: Boolean
        get() = !cookie.isNullOrBlank()
}

class SessionStore(context: Context) {
    private val store = context.sessionDataStore

    val session: Flow<Session> = store.data.map {
        Session(cookie = it[COOKIE], name = it[NAME], profileId = it[PROFILE])
    }

    suspend fun cookie(): String? = session.first().cookie?.takeIf { it.isNotBlank() }

    suspend fun save(cookie: String) {
        store.edit { it[COOKIE] = cookie }
    }

    suspend fun saveProfile(name: String?, profileId: String?) {
        store.edit {
            if (name != null) it[NAME] = name else it.remove(NAME)
            if (profileId != null) it[PROFILE] = profileId else it.remove(PROFILE)
        }
    }

    suspend fun clear() {
        store.edit { it.clear() }
    }

    private companion object {
        val COOKIE = stringPreferencesKey("cookie")
        val NAME = stringPreferencesKey("name")
        val PROFILE = stringPreferencesKey("profile_id")
    }
}

package com.archieapps.maratona

import android.content.Context
import com.archieapps.maratona.core.cache.LayoutHints
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.DataChanges
import com.archieapps.maratona.core.data.EventRepository
import com.archieapps.maratona.core.data.ProfileRepository
import com.archieapps.maratona.core.data.ReadingRepository
import com.archieapps.maratona.core.data.ShelfRepository
import com.archieapps.maratona.core.data.SocialRepository
import com.archieapps.maratona.core.net.TrpcClient
import com.archieapps.maratona.core.session.SessionStore
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context, val http: OkHttpClient = defaultHttp()) {
    val session = SessionStore(context)
    val dataChanges = DataChanges()
    private val client = TrpcClient(http, session)
    val reading = ReadingRepository(client, dataChanges)
    val shelves = ShelfRepository(client, dataChanges)
    val events = EventRepository(client, dataChanges)
    val social = SocialRepository(client, dataChanges)
    val profiles = ProfileRepository(client, dataChanges)
    val auth = AuthRepository(http, session, reading)
    val hints = LayoutHints(context)
}

private fun defaultHttp(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .build()

package io.github.ezio4518.questline.system

import android.content.Context
import androidx.core.content.edit
import io.github.ezio4518.questline.core.sync.Session
import io.github.ezio4518.questline.core.sync.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The backup rules of the app leave this file out. */
private const val FILE = "account"
private const val SESSION = "session"

/** In the app's own folder, which no other app can read. */
class StoredSession(private val context: Context) : SessionStore {
    private val prefs get() = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun read(): Session? = withContext(Dispatchers.IO) {
        try {
            prefs.getString(SESSION, null)?.let { json.decodeFromString<Session>(it) }
        } catch (_: SerializationException) {
            // The user can sign in again, but not repair this.
            null
        }
    }

    override suspend fun write(session: Session?) = withContext(Dispatchers.IO) {
        prefs.edit(commit = true) { putString(SESSION, session?.let(json::encodeToString)) }
    }
}

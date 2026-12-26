package io.github.ezio4518.questline.core.sync

import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

/** A token that ends during a request would cost a second one. */
private val EARLY = 1.minutes

/** Who is signed in on this phone. Its functions throw a [SyncException]. */
class Account(
    private val supabase: Supabase,
    private val store: SessionStore,
    private val clock: Clock = Clock.System
) {
    // The server ends the whole login when two calls use one refresh token at different times.
    private val oneAtATime = Mutex()
    private val current = MutableStateFlow<Session?>(null)
    private var isRead = false

    val session: Flow<Session?> = flow {
        oneAtATime.withLock { read() }
        emitAll(current)
    }

    /** @param nonce the raw one. Google got only its hash, which proves that both belong together. */
    suspend fun signIn(idToken: String, nonce: String): User = oneAtATime.withLock {
        val before = read()
        val session = login("id_token") {
            put("provider", "google")
            put("id_token", idToken)
            put("nonce", nonce)
        }
        write(session.copy(syncedAt = before?.syncedAt.takeIf { before?.userId == session.userId }))
        User(session.userId, session.email)
    }

    /** Ends the login on this phone, also when the server can't be told. */
    suspend fun signOut() = oneAtATime.withLock {
        val session = read() ?: return@withLock
        write(null)
        try {
            supabase.post("auth/v1/logout?scope=local", session.accessToken, NOTHING)
        } catch (_: RefusedException) {
            // It had ended already.
        } catch (_: SyncException) {
            // Nobody has the token any more, so it only stays unused.
        }
    }

    /** Deletes the account and everything that the server has of it. */
    suspend fun delete() {
        val userId = session.first()?.userId ?: throw SyncException(SyncProblem.SIGNED_OUT)
        call(userId) { token -> supabase.post("rest/v1/rpc/delete_account", token, NOTHING) }
        oneAtATime.withLock { write(null) }
    }

    /** Everything of [userId] was on the server at the moment [at]. */
    suspend fun synced(userId: String, at: Instant): Unit = oneAtATime.withLock {
        val session = read()
        if (session?.userId == userId) write(session.copy(syncedAt = at))
    }

    /** Runs [request] with a token of [userId] that works, or finds out that the login is over. */
    internal suspend fun <T> call(userId: String, request: suspend (token: String) -> T): T {
        val token = token(userId, refused = null)
        return try {
            request(token)
        } catch (e: RefusedException) {
            if (e.status !in LOGIN_IN_DOUBT) throw e.asSyncException()
            retry(userId, token, request)
        }
    }

    private suspend fun <T> retry(
        userId: String,
        refused: String,
        request: suspend (token: String) -> T
    ): T = try {
        request(token(userId, refused))
    } catch (e: RefusedException) {
        throw e.asSyncException()
    }

    private suspend fun token(userId: String, refused: String?): String = oneAtATime.withLock {
        val session = read()?.takeIf { it.userId == userId && !it.isOver }
            ?: throw SyncException(SyncProblem.SIGNED_OUT)
        val works = session.accessToken != refused && clock.now() < session.expiresAt - EARLY
        if (works) session.accessToken else refresh(session).accessToken
    }

    private suspend fun refresh(old: Session): Session = try {
        login("refresh_token") { put("refresh_token", old.refreshToken) }
            .copy(syncedAt = old.syncedAt)
            .also { write(it) }
    } catch (e: SyncException) {
        if (e.problem == SyncProblem.SIGNED_OUT) write(old.copy(isOver = true))
        throw e
    }

    private suspend fun login(grant: String, proof: JsonObjectBuilder.() -> Unit): Session {
        val answer = try {
            supabase.post("auth/v1/token?grant_type=$grant", token = null, buildJsonObject(proof))
        } catch (e: RefusedException) {
            // Without a code it wasn't the login service that said no.
            val isOver = e.code != null && e.status in REFUSED_LOGIN
            throw if (isOver) SyncException(SyncProblem.SIGNED_OUT, e) else e.asSyncException()
        }
        return answer.toLogin().toSession(clock.now())
    }

    private suspend fun read(): Session? {
        if (!isRead) {
            current.value = store.read()
            isRead = true
        }
        return current.value
    }

    private suspend fun write(session: Session?) {
        store.write(session)
        current.value = session
    }

    private companion object {
        val NOTHING = JsonObject(emptyMap())
        val REFUSED_LOGIN = setOf(400, 401, 403, 404)

        /** 409 is what a push gets when the account was deleted on another phone. */
        val LOGIN_IN_DOUBT = setOf(401, 409)
    }
}

internal fun RefusedException.asSyncException() = SyncException(SyncProblem.OTHER, this)

@Serializable
private class Login(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Long,
    val user: LoginUser
) {
    fun toSession(now: Instant) =
        Session(user.id, user.email, accessToken, refreshToken, now + expiresIn.seconds)
}

@Serializable
private class LoginUser(val id: String, val email: String? = null)

private val json = Json { ignoreUnknownKeys = true }

private fun JsonElement.toLogin(): Login = try {
    json.decodeFromJsonElement(this)
} catch (_: SerializationException) {
    // Its message quotes the answer, which has the tokens.
    throw SyncException(SyncProblem.OTHER)
}

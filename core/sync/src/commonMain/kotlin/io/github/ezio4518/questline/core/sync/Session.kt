package io.github.ezio4518.questline.core.sync

import kotlin.time.Instant
import kotlinx.serialization.Serializable

data class User(val id: String, val email: String?)

/**
 * A login on this phone. It is as good as a password, so it must not get into a log or a backup.
 *
 * @property isOver the server doesn't accept it any more, so the user has to sign in again.
 * @property syncedAt the last time that everything was on the server.
 */
@Serializable
data class Session(
    val userId: String,
    val email: String?,
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Instant,
    val isOver: Boolean = false,
    val syncedAt: Instant? = null
) {
    override fun toString() = "Session(isOver=$isOver, syncedAt=$syncedAt)"
}

interface SessionStore {
    suspend fun read(): Session?

    suspend fun write(session: Session?)
}

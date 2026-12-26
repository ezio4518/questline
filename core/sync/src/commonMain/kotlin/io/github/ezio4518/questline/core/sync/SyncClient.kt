package io.github.ezio4518.questline.core.sync

import kotlinx.serialization.json.JsonObject

/** Names one row for all phones. [kind] is the table. */
data class RowKey(val kind: String, val id: String)

/** @property body never null, because a deleted row stays, marked. */
data class SyncRow(val key: RowKey, val body: JsonObject)

/**
 * @property revision the newest push that is in [rows]. Without rows it is the newest one that the
 * server has, which is lower than expected only when the server lost its data.
 */
data class Pull(val rows: List<SyncRow>, val revision: Long)

/** The server, as in `docs/adr/0017-sync.md`. Every function throws a [SyncException]. */
interface SyncClient {
    /** Every row that changed after revision [after]. */
    suspend fun pull(after: Long): Pull

    /**
     * Saves all of [rows], at most [MAX_ROWS], or none.
     *
     * @return the new revision. Null when the server has something newer than [known].
     */
    suspend fun push(known: Long, rows: List<SyncRow>): Long?

    companion object {
        const val MAX_ROWS = 500
    }
}

enum class SyncProblem {
    OFFLINE,

    /** The login is gone. Only the user can bring it back. */
    SIGNED_OUT,

    /** A newer version of the app wrote something that this one doesn't know. */
    APP_TOO_OLD,
    OTHER
}

class SyncException(val problem: SyncProblem, cause: Throwable? = null) :
    Exception("Sync failed: $problem", cause)

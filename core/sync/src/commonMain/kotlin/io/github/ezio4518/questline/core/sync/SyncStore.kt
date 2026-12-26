package io.github.ezio4518.questline.core.sync

/** The phone's side of the sync. Each function is one transaction. */
interface SyncStore {
    /**
     * Gets ready to sync with the account [userId].
     *
     * @return the newest revision that this phone has seen. 0 for an account that is new here.
     */
    suspend fun begin(userId: String): Long

    /**
     * Merges what other phones changed into the own rows.
     *
     * @throws SyncException with [SyncProblem.APP_TOO_OLD], and then nothing was changed.
     */
    suspend fun apply(pull: Pull)

    /** What the server doesn't have yet. A row comes after the rows that it needs. */
    suspend fun changes(): List<SyncRow>

    /** The server has [rows] now. A change that the user made in the meantime stays a change. */
    suspend fun pushed(rows: List<SyncRow>, revision: Long)

    /** The server lost its data, so everything on this phone is a change again. */
    suspend fun forgetServer()
}

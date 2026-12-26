package io.github.ezio4518.questline.core.testing

import io.github.ezio4518.questline.core.sync.Pull
import io.github.ezio4518.questline.core.sync.RowKey
import io.github.ezio4518.questline.core.sync.SyncClient
import io.github.ezio4518.questline.core.sync.SyncException
import io.github.ezio4518.questline.core.sync.SyncProblem
import io.github.ezio4518.questline.core.sync.SyncRow
import kotlinx.serialization.json.JsonObject

/** Does what `supabase/migrations` does, for one account. */
class FakeSyncServer : SyncClient {
    private class Stored(val body: JsonObject, val revision: Long)

    private val stored = linkedMapOf<RowKey, Stored>()
    var revision = 0L
        private set

    /** Every call fails with it. */
    var problem: SyncProblem? = null

    /** The next push is saved, but its answer gets lost on the way. */
    var losesNextAnswer = false

    /** Runs once before the next push, as another phone that is faster. */
    var beforeNextPush: (suspend () -> Unit)? = null

    val rows: Map<RowKey, JsonObject>
        get() = stored.mapValues { it.value.body }

    fun put(key: RowKey, body: JsonObject) {
        revision++
        stored[key] = Stored(body, revision)
    }

    fun loseEverything() {
        stored.clear()
        revision = 0
    }

    override suspend fun pull(after: Long): Pull {
        failIfAsked()
        val newer = stored.filterValues {
            it.revision > after
        }.entries.sortedBy { it.value.revision }
        return Pull(newer.map { SyncRow(it.key, it.value.body) }, revision)
    }

    override suspend fun push(known: Long, rows: List<SyncRow>): Long? {
        failIfAsked()
        require(rows.size in 1..SyncClient.MAX_ROWS) { "A push of ${rows.size} rows" }
        beforeNextPush?.also { beforeNextPush = null }?.invoke()
        if (known != revision) return null
        revision++
        rows.forEach { stored[it.key] = Stored(it.body, revision) }
        if (losesNextAnswer) {
            losesNextAnswer = false
            throw SyncException(SyncProblem.OFFLINE)
        }
        return revision
    }

    private fun failIfAsked() {
        problem?.let { throw SyncException(it) }
    }
}

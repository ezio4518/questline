package io.github.ezio4518.questline.core.data

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import io.github.ezio4518.questline.core.sync.Pull
import io.github.ezio4518.questline.core.sync.RowKey
import io.github.ezio4518.questline.core.sync.SyncRow
import io.github.ezio4518.questline.core.sync.SyncStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** [SyncStore] on the phone's own database. */
internal class RoomSyncStore(
    private val database: QuestlineDatabase,
    settings: SettingsRepository
) : SyncStore {
    private val dao = database.syncDao()
    private val tables = syncedTables(database, settings)

    override suspend fun begin(userId: String): Long = database.withWriteTransaction {
        val state = dao.state()
        if (state?.userId == userId) {
            state.revision
        } else {
            start(userId)
            0
        }
    }

    override suspend fun forgetServer() = database.withWriteTransaction {
        dao.state()?.let { start(it.userId) } ?: Unit
    }

    private suspend fun start(userId: String) {
        dao.deleteBases()
        dao.save(SyncStateEntity(userId, revision = 0))
    }

    /** The settings are saved last. They are in a file, which a failed transaction can't take back. */
    override suspend fun apply(pull: Pull) = database.withWriteTransaction {
        val pulled = pull.rows.groupBy { it.key.kind }
        if (pulled.keys.any { kind -> tables.none { it.kind == kind } }) appIsTooOld()

        val bases = bases()
        // A new phone opened its first day today. The days since the last one of the backup would
        // stay without a record.
        val isNewPhone = bases.isEmpty() && database.dayDao().records().isEmpty()
        for (table in tables) {
            val takesTheirs = isNewPhone && table.kind == DAY_STATE
            val mine =
                if (table.kind in pulled && !takesTheirs) table.bodies() else emptyMap()
            for (row in pulled[table.kind].orEmpty()) {
                val base = bases[row.key] ?: table.firstBase
                val saved = table.save(base, mine[row.key.id]?.over(base), row.body)
                if (table.kind == TASK && saved.isMovedBy(row.body, base)) {
                    dao.deleteOwnRollovers(row.key.id, PUSH_EVENT)
                }
                dao.save(SyncBaseEntity(table.kind, row.key.id, row.body.toString()))
            }
        }
        setRevision(pull.revision)
    }

    override suspend fun changes(): List<SyncRow> = database.withReadTransaction {
        val bases = bases()
        tables.flatMap { table ->
            table.bodies().mapNotNull { (id, own) ->
                val key = RowKey(table.kind, id)
                val base = bases[key]
                SyncRow(key, own.over(base)).takeIf { it.body != base }
            }
        }
    }

    override suspend fun pushed(rows: List<SyncRow>, revision: Long) =
        database.withWriteTransaction {
            rows.forEach { dao.save(SyncBaseEntity(it.key.kind, it.key.id, it.body.toString())) }
            setRevision(revision)
        }

    private suspend fun setRevision(revision: Long) =
        dao.save(checkNotNull(dao.state()) { "begin comes first" }.copy(revision = revision))

    private suspend fun bases(): Map<RowKey, JsonObject> = dao.bases()
        .associate { RowKey(it.kind, it.id) to Json.parseToJsonElement(it.body).jsonObject }
}

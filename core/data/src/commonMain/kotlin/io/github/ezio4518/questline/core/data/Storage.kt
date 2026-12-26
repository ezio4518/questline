package io.github.ezio4518.questline.core.data

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.sync.SyncStore
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Goes up when a reader of an older file would misread a new one. */
private const val EXPORT_FORMAT = 1

private val prettyJson = Json { prettyPrint = true }

/** The database of this phone, for the app and for the sync. */
class Storage internal constructor(
    private val database: QuestlineDatabase,
    settings: SettingsRepository
) {
    val tasks: TaskRepository = RoomTaskRepository(database)
    val sync: SyncStore = RoomSyncStore(database, settings)
    private val tables = syncedTables(database, settings)

    /** Every task that isn't deleted, the finished ones of long ago too. */
    suspend fun allTasks(): List<Task> =
        database.syncDao().tasks().filter { it.deletedAt == null }.map { it.toModel() }

    /** All that a backup has, as one JSON object with a list for each kind of row. */
    suspend fun asJson(at: Instant): String {
        val rows = database.withReadTransaction {
            tables.associate { table ->
                table.kind to JsonArray(table.bodies().values.filterNot { it.isDeleted })
            }
        }
        val about = mapOf(
            "app" to JsonPrimitive("Questline"),
            "format" to JsonPrimitive(EXPORT_FORMAT),
            "exportedAt" to JsonPrimitive(at.toString())
        )
        return prettyJson.encodeToString(JsonObject(about + rows))
    }

    /** Removes every task from this phone. The settings stay. */
    suspend fun erase() = database.withWriteTransaction {
        database.syncDao().deleteBases()
        with(database.eraseDao()) {
            // Children first, because of the foreign keys.
            eraseItems()
            erasePushes()
            eraseTasks()
            eraseRecords()
            eraseDay()
            eraseState()
        }
    }
}

private val JsonObject.isDeleted: Boolean
    get() = this["deletedAt"].let { it != null && it != JsonNull }

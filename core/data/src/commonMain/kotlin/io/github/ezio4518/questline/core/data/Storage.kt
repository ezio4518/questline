package io.github.ezio4518.questline.core.data

import androidx.room3.withWriteTransaction
import io.github.ezio4518.questline.core.sync.SyncStore

/** The database of this phone, for the app and for the sync. */
class Storage internal constructor(
    private val database: QuestlineDatabase,
    settings: SettingsRepository
) {
    val tasks: TaskRepository = RoomTaskRepository(database)
    val sync: SyncStore = RoomSyncStore(database, settings)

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

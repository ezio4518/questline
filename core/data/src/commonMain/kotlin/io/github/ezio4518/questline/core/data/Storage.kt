package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.sync.SyncStore

/** The database of this phone, for the app and for the sync. */
class Storage internal constructor(database: QuestlineDatabase, settings: SettingsRepository) {
    val tasks: TaskRepository = RoomTaskRepository(database)
    val sync: SyncStore = RoomSyncStore(database, settings)
}

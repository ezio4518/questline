package io.github.ezio4518.questline.core.data

import androidx.room3.Room
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** Call it once for the whole app. Two open copies wouldn't tell each other about changes. */
@OptIn(ExperimentalForeignApi::class)
fun openTaskRepository(): TaskRepository {
    val folder = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    )
    val path = checkNotNull(folder?.path) { "There is no folder for the database" }
    val builder = Room.databaseBuilder<QuestlineDatabase>("$path/$DATABASE_NAME")
    return RoomTaskRepository(builder.open())
}

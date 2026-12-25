package io.github.ezio4518.questline.core.data

import android.content.Context
import androidx.room3.Room

/** Call it once for the whole app. Two open copies wouldn't tell each other about changes. */
fun openTaskRepository(context: Context, fileName: String = DATABASE_NAME): TaskRepository {
    val file = context.applicationContext.getDatabasePath(fileName)
    val builder = Room.databaseBuilder<QuestlineDatabase>(context.applicationContext, file.path)
    return RoomTaskRepository(builder.open())
}

package io.github.ezio4518.questline.core.data

import android.content.Context
import androidx.room3.Room

/** Call it once for the whole app. Two open copies wouldn't tell each other about changes. */
fun openStorage(
    context: Context,
    settings: SettingsRepository,
    fileName: String = DATABASE_NAME
): Storage {
    val builder = Room.databaseBuilder<QuestlineDatabase>(context.applicationContext, fileName)
    return Storage(builder.open(), settings)
}

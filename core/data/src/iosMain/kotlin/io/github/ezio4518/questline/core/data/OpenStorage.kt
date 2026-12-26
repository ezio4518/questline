package io.github.ezio4518.questline.core.data

import androidx.room3.Room

/** Call it once for the whole app. Two open copies wouldn't tell each other about changes. */
fun openStorage(settings: SettingsRepository): Storage {
    val builder = Room.databaseBuilder<QuestlineDatabase>("${appFolder()}/$DATABASE_NAME")
    return Storage(builder.open(), settings)
}

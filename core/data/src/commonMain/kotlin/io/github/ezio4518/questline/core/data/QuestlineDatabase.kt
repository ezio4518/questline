package io.github.ezio4518.questline.core.data

import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

internal const val DATABASE_NAME = "questline.db"

@Database(
    entities = [
        TaskEntity::class,
        PushEventEntity::class,
        ChecklistItemEntity::class,
        DayStateEntity::class,
        DayRecordEntity::class
    ],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)]
)
@ColumnTypeConverters(Converters::class)
@ConstructedBy(QuestlineDatabaseConstructor::class)
internal abstract class QuestlineDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    abstract fun dayDao(): DayDao
}

// Room writes the actual objects, which the compiler can't see yet when it checks this file.
@Suppress("KotlinNoActualForExpect")
internal expect object QuestlineDatabaseConstructor : RoomDatabaseConstructor<QuestlineDatabase> {
    override fun initialize(): QuestlineDatabase
}

internal fun RoomDatabase.Builder<QuestlineDatabase>.open(): QuestlineDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

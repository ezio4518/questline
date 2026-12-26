package io.github.ezio4518.questline.core.data

import androidx.room3.Dao
import androidx.room3.Query

/** Empties the tables, for somebody who doesn't want to leave tasks on this phone. */
@Dao
internal interface EraseDao {
    @Query("DELETE FROM checklist_item")
    suspend fun eraseItems()

    @Query("DELETE FROM push_event")
    suspend fun erasePushes()

    @Query("DELETE FROM task")
    suspend fun eraseTasks()

    @Query("DELETE FROM day_record")
    suspend fun eraseRecords()

    @Query("DELETE FROM day_state")
    suspend fun eraseDay()

    @Query("DELETE FROM sync_state")
    suspend fun eraseState()
}

package io.github.ezio4518.questline.core.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * Tasks and what belongs to them.
 *
 * REPLACE deletes the old row and adds the new one. That is safe only while no foreign key cascades,
 * or saving a task would delete its checklist.
 */
@Dao
internal interface TaskDao {
    @Query("SELECT * FROM task WHERE deletedAt IS NULL")
    suspend fun tasks(): List<TaskEntity>

    /** Finds a deleted one too. */
    @Query("SELECT * FROM task WHERE id = :id")
    suspend fun anyTask(id: String): TaskEntity?

    @Query("SELECT * FROM checklist_item WHERE deletedAt IS NULL")
    suspend fun checklist(): List<ChecklistItemEntity>

    @Query("SELECT * FROM push_event WHERE taskId = :taskId AND deletedAt IS NULL ORDER BY at")
    fun pushHistory(taskId: String): Flow<List<PushEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(push: PushEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(item: ChecklistItemEntity)

    @Query("UPDATE task SET deletedAt = :at, updatedAt = :at WHERE id = :id")
    suspend fun deleteTask(id: String, at: Instant)

    @Query("UPDATE push_event SET deletedAt = :at, updatedAt = :at WHERE id = :id")
    suspend fun deletePush(id: String, at: Instant)

    @Query("UPDATE checklist_item SET deletedAt = :at, updatedAt = :at WHERE id = :id")
    suspend fun deleteItem(id: String, at: Instant)
}

package io.github.ezio4518.questline.core.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query

/** Reads whole tables, deleted rows too, because each of them can hold a change. */
@Dao
internal interface SyncDao {
    /** A repeat comes after the task that it repeats, which is always older. */
    @Query("SELECT * FROM task ORDER BY createdAt")
    suspend fun tasks(): List<TaskEntity>

    @Query("SELECT * FROM checklist_item")
    suspend fun items(): List<ChecklistItemEntity>

    @Query("SELECT * FROM push_event")
    suspend fun pushes(): List<PushEventEntity>

    @Query("SELECT * FROM sync_base")
    suspend fun bases(): List<SyncBaseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(base: SyncBaseEntity)

    @Query("DELETE FROM sync_base")
    suspend fun deleteBases()

    @Query("SELECT * FROM sync_state")
    suspend fun state(): SyncStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(state: SyncStateEntity)

    /** What a rollover of this phone noted, and no other phone has heard of. */
    @Query(
        "DELETE FROM push_event WHERE taskId = :taskId AND auto = 1 " +
            "AND id NOT IN (SELECT id FROM sync_base WHERE kind = :kind)"
    )
    suspend fun deleteOwnRollovers(taskId: String, kind: String)
}

package io.github.ezio4518.questline.core.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query

/** What the day rules remember. */
@Dao
internal interface DayDao {
    @Query("SELECT * FROM day_state")
    suspend fun state(): DayStateEntity?

    @Query("SELECT * FROM day_record")
    suspend fun records(): List<DayRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(day: DayStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(record: DayRecordEntity)
}

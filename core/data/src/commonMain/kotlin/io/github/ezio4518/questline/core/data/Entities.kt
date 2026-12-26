package io.github.ezio4518.questline.core.data

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.TaskSource
import io.github.ezio4518.questline.core.model.Tier
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

// The tables, as in docs/db/erd.md. updatedAt and deletedAt are for the sync: a deleted row stays,
// marked, so that the other phones can hear about it. updatedAt is when the user changed the row, and
// not a rollover, or a phone that wakes up late would win over a decision on another one.
//
// The sync sends the first five as JSON. A new column needs a default there, because another phone
// can have an older version of the app.

@Serializable
@Entity(
    tableName = "task",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["repeatOf"],
            deferred = true
        )
    ],
    indices = [
        Index("plannedDate", "tier", "rank", name = "idx_task_day_tier_rank"),
        Index("closedAt", name = "idx_task_closed"),
        Index("repeatOf", name = "idx_task_repeat_of")
    ]
)
internal data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val tier: Tier,
    val rank: String,
    val plannedDate: LocalDate?,
    val dueDate: LocalDate?,
    val reminderTime: LocalTime?,
    val notes: String?,
    val estimateMin: Int?,
    val repeatRule: String?,
    val pushCount: Int,
    val needsDecision: Boolean,
    val overdue: Boolean,
    val untouchedDays: Int,
    val status: StoredStatus,
    val outcome: Outcome?,
    val closedAt: Instant?,
    val repeatOf: String?,
    val linkedEventId: String?,
    val source: TaskSource,
    val sourceId: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null
)

internal enum class StoredStatus { OPEN, DONE, DROPPED }

@Serializable
@Entity(
    tableName = "push_event",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            deferred = true
        )
    ],
    indices = [Index("taskId", "at", name = "idx_pushevent_task_at")]
)
internal data class PushEventEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val at: Instant,
    val fromDate: LocalDate,
    val toDate: LocalDate,
    val auto: Boolean,
    val updatedAt: Instant,
    val deletedAt: Instant? = null
)

@Serializable
@Entity(
    tableName = "checklist_item",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            deferred = true
        )
    ],
    indices = [Index("taskId", "rank", name = "idx_checklist_task_rank")]
)
internal data class ChecklistItemEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val title: String,
    val rank: String,
    val done: Boolean,
    val updatedAt: Instant,
    val deletedAt: Instant? = null
)

/** One row at most, so its key never changes. */
@Serializable
@Entity(tableName = "day_state")
internal data class DayStateEntity(
    val lastRolloverDate: LocalDate?,
    val lastActiveDate: LocalDate?,
    val lastSweepDate: LocalDate?,
    val lastLockInDate: LocalDate?,
    val lastWrapUpDate: LocalDate?,
    @Transient @PrimaryKey val id: Int = 0
)

@Serializable
@Entity(tableName = "day_record")
internal data class DayRecordEntity(
    @PrimaryKey val date: LocalDate,
    val mainTotal: Int,
    val mainDone: Int
)

/** What the server has of a row, so that a difference is a change of the user. */
@Entity(tableName = "sync_base", primaryKeys = ["kind", "id"])
internal data class SyncBaseEntity(val kind: String, val id: String, val body: String)

/**
 * How far the sync is. One row at most, so its key never changes.
 *
 * @property userId the account that `sync_base` belongs to.
 */
@Entity(tableName = "sync_state")
internal data class SyncStateEntity(
    val userId: String,
    val revision: Long,
    @PrimaryKey val id: Int = 0
)

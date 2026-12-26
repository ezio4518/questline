package io.github.ezio4518.questline.core.model

import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * One thing the user wants to do. A change is a new copy, and every copy is checked again.
 *
 * Error messages here must never hold the title or notes, because crash reports leave the phone.
 *
 * @property plannedDate the app's day, which starts at the user's day boundary and not at midnight.
 * Null means the Vault.
 * @property reminderTime a clock time and not an instant, so the reminder moves with [plannedDate].
 * @property pushCount how often the task was pushed since the user last decided on it.
 * @property needsDecision true from the third push until the user picks one of the four choices.
 * @property overdue true once a Main Quest task was pushed. It drives the red tag.
 * @property untouchedDays how many days a Bonus task rolled over with no change by the user.
 * @property repeatOf the finished task that this one repeats.
 */
data class Task(
    val id: TaskId,
    val title: String,
    val tier: Tier,
    val rank: Rank,
    val createdAt: Instant,
    val plannedDate: LocalDate? = null,
    val dueDate: LocalDate? = null,
    val reminderTime: LocalTime? = null,
    val notes: String? = null,
    val estimateMin: Int? = null,
    val repeatRule: RepeatRule? = null,
    val pushCount: Int = 0,
    val status: TaskStatus = TaskStatus.Open,
    val linkedEventId: EventId? = null,
    val source: TaskSource = TaskSource.APP,
    val sourceId: String? = null,
    val needsDecision: Boolean = false,
    val overdue: Boolean = false,
    val untouchedDays: Int = 0,
    val repeatOf: TaskId? = null
) {
    init {
        require(title.isNotBlank()) { "A title can't be blank" }
        require(title.length <= MAX_TITLE_LENGTH) {
            "A title has at most $MAX_TITLE_LENGTH characters, got ${title.length}"
        }
        require(pushCount in 0..MAX_PUSH_COUNT) {
            "pushCount must be 0 to $MAX_PUSH_COUNT, got $pushCount"
        }
        require(estimateMin == null || estimateMin in MIN_ESTIMATE_MIN..MAX_ESTIMATE_MIN) {
            "estimateMin must be $MIN_ESTIMATE_MIN to $MAX_ESTIMATE_MIN, got $estimateMin"
        }
        require(!needsDecision || pushCount > 0) { "Only a pushed task can need a decision" }
        require(untouchedDays >= 0) { "untouchedDays can't be negative, got $untouchedDays" }
    }

    companion object {
        const val MAX_TITLE_LENGTH = 140

        /** The server takes no more, and one row that it refuses would stop the whole backup. */
        const val MAX_NOTES_LENGTH = 20_000
        const val MAX_PUSH_COUNT = 3
        const val MIN_ESTIMATE_MIN = 5
        const val MAX_ESTIMATE_MIN = 480
    }
}

/** Priority is the tier and then the rank. There is no high, medium or low. */
enum class Tier { MAIN, SIDE, BONUS }

/** Who owns the task. Connectors such as Google Tasks add their own value later. */
enum class TaskSource { APP }

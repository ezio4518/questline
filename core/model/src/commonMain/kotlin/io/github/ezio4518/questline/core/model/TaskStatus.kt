package io.github.ezio4518.questline.core.model

import kotlin.time.Instant

/**
 * Where a task stands. Each state carries its own data, so an open task can't have a completion
 * time and a done task can't miss its outcome.
 */
sealed interface TaskStatus {
    data object Open : TaskStatus

    data class Done(val at: Instant, val outcome: Outcome) : TaskStatus

    /** The user chose Let it go. */
    data class Dropped(val at: Instant) : TaskStatus
}

/** When a done task was finished, compared with its due date. */
enum class Outcome { EARLY, ON_TIME, LATE }

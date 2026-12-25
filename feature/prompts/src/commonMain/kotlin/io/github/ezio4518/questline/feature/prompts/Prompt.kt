package io.github.ezio4518.questline.feature.prompts

import androidx.compose.runtime.Immutable
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.TaskId
import kotlinx.datetime.LocalDate

/** A question that has to be answered before the user goes on. */
@Immutable
sealed interface Prompt {
    val id: TaskId

    data class ConfirmPush(override val id: TaskId, val title: String) : Prompt

    /** @property planned the day to start from, which is never before [today]. */
    data class PickDate(override val id: TaskId, val planned: LocalDate, val today: LocalDate) :
        Prompt

    /** @property since the day that the task was first pushed away from. */
    data class FinalBoss(
        override val id: TaskId,
        val title: String,
        val pushCount: Int,
        val since: LocalDate?,
        val today: LocalDate
    ) : Prompt
}

/** The four ways out of Final Boss. */
enum class FinalBossChoice { DO_IT_TODAY, PICK_DATE, SEND_TO_VAULT, LET_GO }

sealed interface PromptAnswer {
    data class Push(val id: TaskId) : PromptAnswer

    data class Choose(val id: TaskId, val choice: FinalBossChoice) : PromptAnswer

    data class Date(val id: TaskId, val date: LocalDate) : PromptAnswer

    /** No answer. Final Boss doesn't take it. */
    data object Close : PromptAnswer
}

/**
 * The day that the last [count] pushes started from. The history also holds the pushes before an
 * earlier decision. After a decision the task starts from another day, so the chain breaks there.
 */
internal fun List<PushEvent>.startOfLast(count: Int): LocalDate? {
    val latestFirst = sortedByDescending { it.at }.take(count)
    val unbroken = latestFirst.zipWithNext().takeWhile { (later, earlier) ->
        later.fromDate == earlier.toDate
    }
    return latestFirst.getOrNull(unbroken.size)?.fromDate
}

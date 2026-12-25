package io.github.ezio4518.questline.feature.rituals

import androidx.compose.runtime.Immutable
import io.github.ezio4518.questline.core.data.Snapshot
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.carriedOver
import io.github.ezio4518.questline.core.rules.doneToday
import io.github.ezio4518.questline.core.rules.openIn
import io.github.ezio4518.questline.core.rules.openToday
import io.github.ezio4518.questline.core.rules.unfinishedToday
import io.github.ezio4518.questline.feature.components.Section
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.toRowState
import kotlinx.datetime.LocalDate

/**
 * The morning.
 *
 * @property carried what is left to decide on. These tasks are not in [tiers] yet.
 * @property plannedMin the estimates of all tasks in [tiers] and [carried] together.
 */
@Immutable
data class LockInState(
    val date: LocalDate,
    val carried: List<TaskRowState>,
    val tiers: List<Section<Tier>>,
    val plannedMin: Int
)

/** The evening. */
@Immutable
data class WrapUpState(
    val date: LocalDate,
    val done: List<TaskRowState>,
    val open: List<TaskRowState>,
    val tomorrow: List<TaskRowState>
)

/** @param kept the tasks that the user decided to keep a moment ago. */
internal fun lockInState(snapshot: Snapshot, kept: Set<TaskId>): LockInState {
    val today = snapshot.now.today
    val tasks = snapshot.state.tasks
    val carried = tasks.carriedOver(today).filterNot { it.id in kept }
    return LockInState(
        date = today,
        carried = carried.toRows(today),
        tiers = listOf(Tier.MAIN, Tier.SIDE).map { tier ->
            Section(tier, (tasks.openToday(tier, today) - carried.toSet()).toRows(today))
        },
        plannedMin = tasks.unfinishedToday(today).sumOf { it.estimateMin ?: 0 }
    )
}

internal fun wrapUpState(snapshot: Snapshot): WrapUpState {
    val now = snapshot.now
    val tasks = snapshot.state.tasks
    return WrapUpState(
        date = now.today,
        done = tasks.doneToday(now).toRows(now.today),
        open = tasks.unfinishedToday(now.today).toRows(now.today),
        tomorrow = Tier.entries.flatMap { tasks.openIn(it, now.tomorrow) }.toRows(now.today)
    )
}

private fun List<Task>.toRows(today: LocalDate) = map { it.toRowState(today) }

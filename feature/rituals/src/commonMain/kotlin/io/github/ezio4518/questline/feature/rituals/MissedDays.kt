package io.github.ezio4518.questline.feature.rituals

import io.github.ezio4518.questline.core.data.CommandResult
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.ShowCatchUp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * What the days without the app left behind, until the user saw it. There is one for the whole app,
 * because the edge panel can open the day too, and it has no room for Catch-up.
 */
class MissedDays(private val quests: Quests) {
    private val mutableTasksByDay = MutableStateFlow<Map<LocalDate, List<TaskId>>?>(null)

    /** The days on which the tasks were planned at first. Null when there is nothing to show. */
    val tasksByDay: StateFlow<Map<LocalDate, List<TaskId>>?> = mutableTasksByDay.asStateFlow()

    /** To be called before the first command. A result that nobody listens to is gone. */
    fun startIn(scope: CoroutineScope) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            quests.results.collect { result ->
                (result as? CommandResult.Saved)?.decision?.effects
                    ?.firstNotNullOfOrNull { it as? ShowCatchUp }
                    ?.let { mutableTasksByDay.value = it.tasksByDay }
            }
        }
    }

    fun close() {
        mutableTasksByDay.value = null
    }
}

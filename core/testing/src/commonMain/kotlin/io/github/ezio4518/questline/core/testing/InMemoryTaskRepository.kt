package io.github.ezio4518.questline.core.testing

import io.github.ezio4518.questline.core.data.Decision
import io.github.ezio4518.questline.core.data.TaskRepository
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.Effect
import io.github.ezio4518.questline.core.rules.RuleContext
import io.github.ezio4518.questline.core.rules.State
import io.github.ezio4518.questline.core.rules.after
import io.github.ezio4518.questline.core.rules.decide
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** The real rules without a database. [beforeSaving] can wait or fail, as a slow or full disk does. */
class InMemoryTaskRepository(start: State = State()) : TaskRepository {
    override val state = MutableStateFlow(start)

    var beforeSaving: suspend () -> Unit = {}

    override fun pushHistory(id: TaskId): Flow<List<PushEvent>> =
        state.map { state -> state.pushes.filter { it.taskId == id }.sortedBy { it.at } }

    override suspend fun run(command: Command, settings: Settings, context: RuleContext): Decision {
        val before = state.value.copy(settings = settings)
        val effects = decide(before, command, context)
        save(effects.filterIsInstance<Effect.Change>(), context.now.instant)
        return Decision(command, before, effects, context.now.today)
    }

    override suspend fun save(changes: List<Effect.Change>, at: Instant) {
        beforeSaving()
        state.value = state.value.after(changes)
    }
}

package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.Effect
import io.github.ezio4518.questline.core.rules.RuleContext
import io.github.ezio4518.questline.core.rules.State
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** The one way to the stored tasks. Screens don't use it directly, they go through [Quests]. */
interface TaskRepository {
    /**
     * Everything stored, again after every change. One transaction reads it, so a half finished
     * change never shows. The push history is left out, because no rule needs it to decide, and
     * so are the settings, which [Quests] adds.
     */
    val state: Flow<State>

    fun pushHistory(id: TaskId): Flow<List<PushEvent>>

    /**
     * Decides on [command] and saves all of its changes, or none of them. The reading is in the
     * same transaction, so the alarm and the app can't both do the rollover of one day.
     */
    suspend fun run(command: Command, settings: Settings, context: RuleContext): Decision

    /** Saves all of [changes] or none of them. */
    suspend fun save(changes: List<Effect.Change>, at: Instant)
}

/** @property before the state that [effects] were decided on, which Undo needs. */
data class Decision(
    val command: Command,
    val before: State,
    val effects: List<Effect>,
    val today: LocalDate
)

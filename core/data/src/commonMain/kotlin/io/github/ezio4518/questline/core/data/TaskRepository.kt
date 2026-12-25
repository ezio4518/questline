package io.github.ezio4518.questline.core.data

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.rules.AddPush
import io.github.ezio4518.questline.core.rules.CloseDay
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.DeleteItem
import io.github.ezio4518.questline.core.rules.DeleteTask
import io.github.ezio4518.questline.core.rules.Effect
import io.github.ezio4518.questline.core.rules.RemovePush
import io.github.ezio4518.questline.core.rules.RuleContext
import io.github.ezio4518.questline.core.rules.SaveDay
import io.github.ezio4518.questline.core.rules.SaveItem
import io.github.ezio4518.questline.core.rules.SaveTask
import io.github.ezio4518.questline.core.rules.State
import io.github.ezio4518.questline.core.rules.decide
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The one way to the stored tasks. Screens read [state] and change it only through [run]. */
class TaskRepository internal constructor(private val database: QuestlineDatabase) {
    private val taskDao = database.taskDao()
    private val dayDao = database.dayDao()

    /**
     * Everything stored, again after every change. One transaction reads it, so a half finished
     * change never shows. The push history is left out, because no rule needs it to decide.
     */
    val state: Flow<State> = database.invalidationTracker
        .createFlow("task", "checklist_item", "day_state", "day_record")
        .map { database.withReadTransaction { read() } }
        .distinctUntilChanged()

    fun pushHistory(id: TaskId): Flow<List<PushEvent>> =
        taskDao.pushHistory(id.value).map { pushes -> pushes.map { it.toModel() } }

    /**
     * Decides on [command] and saves all of its changes, or none of them. The reading is in the
     * same transaction, so the alarm and the app can't both do the rollover of one day.
     *
     * @return everything that was decided, for the caller to show.
     */
    suspend fun run(command: Command, context: RuleContext): List<Effect> =
        database.withWriteTransaction {
            val effects = decide(read(), command, context)
            effects.filterIsInstance<Effect.Change>().forEach { save(it, context.now.instant) }
            effects
        }

    private suspend fun read() = State(
        tasks = taskDao.tasks().map { it.toModel() },
        checklist = taskDao.checklist().map { it.toModel() },
        day = dayDao.state()?.toModel() ?: DayState(),
        records = dayDao.records().map { it.toModel() }
    )

    private suspend fun save(change: Effect.Change, now: Instant) = when (change) {
        is SaveTask -> taskDao.save(change.task.toEntity(now))
        is DeleteTask -> taskDao.deleteTask(change.id.value, now)
        is AddPush -> taskDao.save(change.push.toEntity(now))
        is RemovePush -> taskDao.deletePush(change.id.value, now)
        is SaveItem -> taskDao.save(change.item.toEntity(now))
        is DeleteItem -> taskDao.deleteItem(change.id.value, now)
        is SaveDay -> dayDao.save(change.day.toEntity())
        is CloseDay -> dayDao.save(change.record.toEntity())
    }
}

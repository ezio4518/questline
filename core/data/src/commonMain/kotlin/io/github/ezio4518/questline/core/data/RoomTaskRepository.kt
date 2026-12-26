package io.github.ezio4518.questline.core.data

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.Settings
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
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus

/** For the time zones, which can put one instant on days that are two apart. */
private val MARGIN = DatePeriod(days = 2)

/** [TaskRepository] on the phone's own database. */
internal class RoomTaskRepository(private val database: QuestlineDatabase) : TaskRepository {
    private val taskDao = database.taskDao()
    private val dayDao = database.dayDao()

    override val state: Flow<State> = database.invalidationTracker
        .createFlow("task", "checklist_item", "day_state", "day_record")
        .map { database.withReadTransaction { read() } }
        .distinctUntilChanged()

    override fun pushHistory(id: TaskId): Flow<List<PushEvent>> =
        taskDao.pushHistory(id.value).map { pushes -> pushes.map { it.toModel() } }

    override suspend fun run(command: Command, settings: Settings, context: RuleContext): Decision =
        database.withWriteTransaction {
            val before = read().copy(settings = settings)
            val effects = decide(before, command, context)
            for (change in effects.filterIsInstance<Effect.Change>()) {
                val lastChange = if (command is Command.ByUser) null else change.lastChange()
                save(change, lastChange ?: context.now.instant)
            }
            Decision(command, before, effects, context.now.today)
        }

    override suspend fun save(changes: List<Effect.Change>, at: Instant) =
        database.withWriteTransaction { changes.forEach { save(it, at) } }

    /** A rollover is no change by the user, so the task keeps the time of the last one. */
    private suspend fun Effect.Change.lastChange(): Instant? =
        (this as? SaveTask)?.let { taskDao.anyTask(it.task.id.value)?.updatedAt }

    /** Leaves out what was closed long ago. No rule asks for it, and there is more of it each day. */
    private suspend fun read(): State {
        val day = dayDao.state()?.toModel() ?: DayState()
        val since = day.lastRolloverDate?.minus(MARGIN) ?: LocalDate.fromEpochDays(0)
        val instant = since.atStartOfDayIn(TimeZone.UTC)
        return State(
            tasks = taskDao.tasksInUse(since, instant).map { it.toModel() },
            checklist = taskDao.checklistInUse(since, instant).map { it.toModel() },
            day = day,
            records = dayDao.records().map { it.toModel() }
        )
    }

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

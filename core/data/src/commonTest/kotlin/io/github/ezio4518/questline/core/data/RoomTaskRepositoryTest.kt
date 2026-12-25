package io.github.ezio4518.questline.core.data

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.room3.useWriterConnection
import androidx.sqlite.SQLiteException
import io.github.ezio4518.questline.core.model.ChecklistItem
import io.github.ezio4518.questline.core.model.ChecklistItemId
import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.NewTask
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.RuleContext
import io.github.ezio4518.questline.core.rules.State
import io.github.ezio4518.questline.core.rules.TaskDetails
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

private val TODAY = LocalDate(2026, 12, 25)
private val NOON = Instant.parse("2026-12-25T12:00:00Z")

class RoomTaskRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder<QuestlineDatabase>().open()
    private val dao = database.taskDao()
    private val repository = RoomTaskRepository(database)
    private var ids = 0

    @AfterTest
    fun close() = database.close()

    private fun context(daysLater: Int = 0) = RuleContext(
        now = Now(NOON + daysLater.days, TimeZone.UTC, LocalTime(4, 0)),
        newId = { "id${ids++}" }
    )

    private suspend fun run(command: Command, daysLater: Int = 0) =
        repository.run(command, Settings(), context(daysLater))

    private suspend fun state(): State = repository.state.first()

    private suspend fun sql(statement: String) = database.useWriterConnection { connection ->
        connection.usePrepared(statement) { it.step() }
    }

    private suspend fun add(title: String, tier: Tier = Tier.SIDE): TaskId {
        run(Command.Add(NewTask(TaskDetails(title), TODAY, tier)))
        return state().tasks.first { it.title == title }.id
    }

    @Test
    fun everyFieldOfATaskComesBack() = runTest {
        val open = Task(
            id = TaskId("a"),
            title = "Pay rent 🏠",
            tier = Tier.MAIN,
            rank = Rank("ai"),
            createdAt = NOON,
            plannedDate = TODAY,
            dueDate = LocalDate(2026, 12, 31),
            reminderTime = LocalTime(9, 30),
            notes = """It's "urgent"; DROP TABLE task""",
            estimateMin = 30,
            repeatRule = RepeatRule(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)),
            pushCount = 2,
            linkedEventId = EventId("event"),
            sourceId = "source",
            needsDecision = true,
            overdue = true,
            untouchedDays = 1
        )
        val tasks = listOf(
            open,
            open.copy(id = TaskId("b"), repeatOf = open.id),
            open.copy(id = TaskId("c"), status = TaskStatus.Done(NOON, Outcome.EARLY)),
            open.copy(id = TaskId("d"), status = TaskStatus.Dropped(NOON)),
            Task(TaskId("e"), "Vault", Tier.BONUS, Rank("i"), createdAt = NOON)
        )
        tasks.forEach { dao.save(it.toEntity(NOON)) }

        assertEquals(tasks.toSet(), state().tasks.toSet())
    }

    @Test
    fun anEmptyDatabaseIsAFreshStart() = runTest {
        assertEquals(State(), state())
    }

    @Test
    fun aChangeIsSavedAndShown() = runTest {
        val id = add("Call the bank", Tier.MAIN)
        run(Command.AddItem(id, "Find the number"))
        run(Command.Complete(id))

        val state = state()
        assertEquals(TaskStatus.Done(NOON, Outcome.ON_TIME), state.tasks.single().status)
        val item = ChecklistItem(ChecklistItemId("id1"), id, "Find the number", Rank("i"))
        assertEquals(listOf(item), state.checklist)
        assertEquals(DayState(lastSweepDate = TODAY), state.day)
    }

    @Test
    fun aFinishedRitualIsRemembered() = runTest {
        run(Command.FinishRitual(Ritual.LOCK_IN, seconds = 20))
        run(Command.FinishRitual(Ritual.WRAP_UP, seconds = 20))
        assertEquals(DayState(lastLockInDate = TODAY, lastWrapUpDate = TODAY), state().day)
    }

    @Test
    fun whoeverWatchesHearsOfEveryChange() = runTest {
        val seen = Channel<State>(Channel.UNLIMITED)
        val watcher = launch { repository.state.collect(seen::send) }
        assertEquals(State(), seen.receive())

        run(Command.Add(NewTask(TaskDetails("Call the bank"), TODAY)))

        assertEquals(listOf("Call the bank"), seen.receive().tasks.map { it.title })
        watcher.cancel()
    }

    @Test
    fun aDeletedTaskIsHiddenButKeptForTheSync() = runTest {
        val id = add("Oops")
        run(Command.AddItem(id, "Step"))
        run(Command.Delete(id), daysLater = 1)

        assertEquals(emptyList(), state().tasks)
        assertEquals(emptyList(), state().checklist)
        val row = assertNotNull(dao.anyTask(id.value))
        assertEquals(NOON + 1.days, row.deletedAt)
        assertEquals(NOON + 1.days, row.updatedAt)
    }

    @Test
    fun aRolloverIsSavedWithItsHistory() = runTest {
        run(Command.OpenApp)
        val id = add("Gym", Tier.MAIN)
        run(Command.OpenApp, daysLater = 1)

        val tomorrow = LocalDate(2026, 12, 26)
        assertEquals(tomorrow, state().tasks.single().plannedDate)
        assertEquals(listOf(TODAY), state().records.map { it.date })
        val push = PushEvent(
            id = repository.pushHistory(id).first().single().id,
            taskId = id,
            at = NOON + 1.days,
            fromDate = TODAY,
            toDate = tomorrow,
            auto = true
        )
        assertEquals(listOf(push), repository.pushHistory(id).first())
    }

    @Test
    fun theAlarmAndTheAppTogetherPushOnce() = runTest {
        run(Command.OpenApp)
        val id = add("Gym", Tier.MAIN)

        withContext(Dispatchers.Default) {
            List(8) { n ->
                val command = if (n % 2 == 0) Command.OpenApp else Command.StartDay
                async {
                    repository.run(command, Settings(), RuleContext(context(1).now) { "push$n" })
                }
            }.awaitAll()
        }

        assertEquals(1, state().tasks.single().pushCount)
        assertEquals(1, repository.pushHistory(id).first().size)
    }

    @Test
    fun aFailureInTheMiddleSavesNothing() = runTest {
        run(Command.OpenApp)
        val id = add("Gym", Tier.MAIN)
        val before = state()
        sql("CREATE TRIGGER fail BEFORE INSERT ON day_state BEGIN SELECT RAISE(ABORT, 'no'); END")

        assertFailsWith<SQLiteException> { run(Command.OpenApp, daysLater = 1) }

        assertEquals(before, state())
        assertEquals(emptyList(), repository.pushHistory(id).first())

        sql("DROP TRIGGER fail")
        run(Command.OpenApp, daysLater = 1)
        assertEquals(1, repository.pushHistory(id).first().size)
    }

    @Test
    fun aRefusedCommandChangesNothing() = runTest {
        run(Command.Add(NewTask(TaskDetails(" "), TODAY)))

        assertEquals(State(), state())
        assertNull(database.dayDao().state())
    }

    @Test
    fun whatWasClosedLongAgoIsNotRead() = runTest {
        run(Command.OpenApp)
        val old = add("Old")
        run(Command.AddItem(old, "Step"))
        run(Command.Complete(old))
        val open = add("Open")
        run(Command.AddItem(open, "Step"))

        run(Command.OpenApp, daysLater = 1)
        assertEquals(setOf("Old", "Open"), state().tasks.map { it.title }.toSet())

        run(Command.OpenApp, daysLater = 10)
        assertEquals(listOf("Open"), state().tasks.map { it.title })
        assertEquals(listOf(open), state().checklist.map { it.taskId })
        assertNotNull(dao.anyTask(old.value))
    }

    @Test
    fun theTasksAreFoundThroughAnIndex() = runTest {
        val sql = "EXPLAIN QUERY PLAN SELECT * FROM task WHERE $IN_USE"
        val plan = database.useReaderConnection { connection ->
            connection.usePrepared(sql) { buildList { while (it.step()) add(it.getText(3)) } }
        }
        assertEquals(emptyList(), plan.filter { it.startsWith("SCAN") })
    }
}

package io.github.ezio4518.questline.core.data

import androidx.room3.Room
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.model.WordingMode
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.NewTask
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.RuleContext
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.sync.RowKey
import io.github.ezio4518.questline.core.sync.SyncEngine
import io.github.ezio4518.questline.core.sync.SyncOutcome
import io.github.ezio4518.questline.core.sync.SyncProblem
import io.github.ezio4518.questline.core.testing.FakeSyncServer
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.RecordingLogger
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private val DAY = LocalDate(2026, 12, 25)
private val MORNING = Instant.parse("2026-12-25T08:00:00Z")
private const val ME = "me"

/** Whole phones with the real rules and the real database, on one server. */
class SyncTest {
    private val server = FakeSyncServer()
    private val phones = mutableListOf<Phone>()
    private var ids = 0

    private inner class Phone {
        val settings = InMemorySettingsRepository()
        val logger = RecordingLogger()
        val database = Room.inMemoryDatabaseBuilder<QuestlineDatabase>().open()
        val repository = RoomTaskRepository(database)
        val store = RoomSyncStore(database, settings)
        val engine = SyncEngine({ server }, store, logger)

        init {
            phones += this
        }

        suspend fun send(command: Command, at: Instant = MORNING) = repository.run(
            command,
            Settings(),
            RuleContext(Now(at, TimeZone.UTC, LocalTime(4, 0))) { "id${ids++}" }
        )

        suspend fun add(title: String, at: Instant = MORNING, tier: Tier = Tier.SIDE): TaskId {
            send(Command.Add(NewTask(TaskDetails(title), DAY, tier)), at)
            return tasks().first { it.title == title }.id
        }

        suspend fun edit(id: TaskId, at: Instant, change: (TaskDetails) -> TaskDetails) =
            send(Command.Edit(id, change), at)

        suspend fun tasks(): List<Task> = repository.state.first().tasks

        suspend fun task(id: TaskId): Task = tasks().first { it.id == id }

        suspend fun pushes(id: TaskId) = repository.pushHistory(id).first()

        suspend fun sync(userId: String = ME) = engine.sync(userId)

        suspend fun synced() = assertTrue(
            sync() is SyncOutcome.Done,
            "${logger.entries.map {
                it.cause
            }}"
        )
    }

    @AfterTest
    fun close() = phones.forEach { it.database.close() }

    @Test
    fun aNewPhoneGetsEverythingBack() = runTest {
        val old = Phone()
        val id = old.add("Visa", tier = Tier.MAIN)
        old.send(Command.AddItem(id, "Photos"))
        old.send(Command.Push(id, confirmed = true))
        old.send(Command.Complete(old.add("Gym")))
        old.send(Command.OpenApp)
        old.settings.update { it.copy(theme = ThemeMode.LIGHT, wording = WordingMode.CLASSIC) }
        old.synced()

        val new = Phone()
        new.synced()

        assertEquals(old.repository.state.first(), new.repository.state.first())
        assertEquals(old.pushes(id), new.pushes(id))
        assertEquals(1, new.pushes(id).size)
        assertEquals(old.settings.settings.value, new.settings.settings.value)
        assertEquals(SyncOutcome.Done(0, 0), new.sync())
    }

    @Test
    fun changesOfOneTaskOnTwoPhonesAreBothKept() = runTest {
        val (a, b) = Phone() to Phone()
        val id = a.add("Visa")
        a.synced()
        b.synced()

        a.edit(id, MORNING + 1.hours) { it.copy(notes = "Bring photos") }
        b.send(Command.Complete(id), MORNING + 2.hours)
        b.synced()
        a.synced()
        b.synced()

        for (phone in listOf(a, b)) {
            assertEquals("Bring photos", phone.task(id).notes)
            assertTrue(phone.task(id).status is TaskStatus.Done)
        }
    }

    @Test
    fun theLaterTitleWinsWhoeverSyncsFirst() = runTest {
        for (lateSyncsFirst in listOf(true, false)) {
            server.loseEverything()
            val (early, late) = Phone() to Phone()
            val id = early.add("Visa")
            early.synced()
            late.synced()
            early.edit(id, MORNING + 1.hours) { it.copy(title = "Early") }
            late.edit(id, MORNING + 2.hours) { it.copy(title = "Late") }

            val order = if (lateSyncsFirst) listOf(late, early) else listOf(early, late)
            (order + order).forEach { it.synced() }

            assertEquals(listOf("Late", "Late"), order.map { it.task(id).title })
        }
    }

    @Test
    fun aDecisionIsTakenAsAWhole() = runTest {
        val (a, b) = Phone() to Phone()
        val (closed, moved) = a.add("Visa") to a.add("Gym", tier = Tier.MAIN)
        a.synced()
        b.synced()

        a.send(Command.Complete(closed), MORNING + 1.hours)
        a.send(Command.Push(moved, confirmed = true), MORNING + 1.hours)
        b.send(Command.LetGo(closed), MORNING + 2.hours)
        b.send(Command.SendToVault(moved), MORNING + 2.hours)
        listOf(a, b, a).forEach { it.synced() }

        for (phone in listOf(a, b)) {
            val rows = phone.database.syncDao().tasks().associateBy { TaskId(it.id) }
            assertEquals(StoredStatus.DROPPED, rows.getValue(closed).status)
            assertNull(rows.getValue(closed).outcome)
            assertNull(rows.getValue(moved).plannedDate)
            assertEquals(0, rows.getValue(moved).pushCount)
        }
    }

    @Test
    fun aDayThatIsOverStaysOver() = runTest {
        val (ahead, behind) = Phone() to Phone()
        ahead.send(Command.OpenApp)
        ahead.synced()
        behind.synced()

        ahead.send(Command.OpenApp, MORNING + 2.days)
        behind.send(Command.OpenApp, MORNING + 1.days)
        listOf(behind, ahead, behind).forEach { it.synced() }

        for (phone in listOf(ahead, behind)) {
            assertEquals(
                DAY + DatePeriod(days = 2),
                phone.repository.state.first().day.lastRolloverDate
            )
        }
    }

    @Test
    fun aRepeatIsSentAfterTheTaskBeforeIt() = runTest {
        val a = Phone()
        val everyDay = RepeatRule(DayOfWeek.entries.toSet())
        a.send(Command.Add(NewTask(TaskDetails("Gym", repeatRule = everyDay), DAY)))
        repeat(4) { day ->
            val open = a.tasks().first { it.status == TaskStatus.Open }
            a.send(Command.Complete(open.id), MORNING + day.days)
        }

        val sent = a.store.changes().filter { it.key.kind == TASK }.map { it.key.id }
        val before = a.database.syncDao().tasks().associate { it.id to it.repeatOf }

        assertEquals(5, sent.size)
        sent.drop(1).zip(sent).forEach { (repeat, first) -> assertEquals(first, before[repeat]) }
    }

    @Test
    fun aRolloverNeverWinsOverADecisionOnTheOtherPhone() = runTest {
        val (used, forgotten) = Phone() to Phone()
        val id = used.add("Visa")
        used.send(Command.OpenApp)
        used.synced()
        forgotten.synced()

        val nextDay = MORNING + 1.days
        used.send(Command.OpenApp, nextDay)
        used.send(Command.PickDate(id, DAY + DatePeriod(days = 6)), nextDay + 1.hours)
        used.synced()
        // It was offline, so it moves the task to its own today first.
        forgotten.send(Command.OpenApp, MORNING + 2.days)
        assertEquals(DAY + DatePeriod(days = 2), forgotten.task(id).plannedDate)
        forgotten.synced()
        used.synced()

        assertEquals(DAY + DatePeriod(days = 6), forgotten.task(id).plannedDate)
        assertEquals(used.task(id), forgotten.task(id))
        assertEquals(used.pushes(id), forgotten.pushes(id))
    }

    @Test
    fun aDayThatBothPhonesOpenedCountsOnePush() = runTest {
        val (a, b) = Phone() to Phone()
        val id = a.add("Visa")
        a.send(Command.OpenApp)
        a.synced()
        b.synced()

        listOf(a, b).forEach { it.send(Command.OpenApp, MORNING + 1.days) }
        listOf(a, b, a).forEach { it.synced() }

        for (phone in listOf(a, b)) {
            assertEquals(1, phone.task(id).pushCount)
            assertEquals(1, phone.pushes(id).size)
        }
    }

    @Test
    fun aTaskFromBeforeTodayComesAlongAfterTheSync() = runTest {
        val (a, b) = Phone() to Phone()
        b.send(Command.OpenApp)
        val id = a.add("Visa")
        a.synced()
        val nextDay = MORNING + 1.days
        b.send(Command.OpenApp, nextDay)
        b.synced()

        b.send(Command.OpenApp, nextDay)

        assertEquals(DAY + DatePeriod(days = 1), b.task(id).plannedDate)
    }

    @Test
    fun aDeletedTaskIsGoneEverywhereAndItsTextToo() = runTest {
        val (a, b) = Phone() to Phone()
        val id = a.add("Secret")
        a.edit(id, MORNING) { it.copy(notes = "Very secret") }
        a.send(Command.AddItem(id, "Secret step"))
        a.synced()
        b.synced()

        a.send(Command.Delete(id), MORNING + 1.hours)
        a.synced()
        b.synced()

        assertEquals(emptyList(), b.tasks())
        assertFalse("ecret" in server.rows.toString())
        assertFalse("ecret" in "${b.database.syncDao().tasks()} ${b.database.syncDao().items()}")
        assertEquals(SyncOutcome.Done(0, 0), a.sync())
    }

    @Test
    fun aPhoneThatIsSlowerPullsAgain() = runTest {
        val (a, b) = Phone() to Phone()
        a.add("From a")
        b.add("From b")
        server.beforeNextPush = { b.synced() }

        a.synced()
        b.synced()

        assertEquals(setOf("From a", "From b"), a.tasks().map { it.title }.toSet())
        assertEquals(a.tasks().toSet(), b.tasks().toSet())
    }

    @Test
    fun aLostAnswerChangesNothing() = runTest {
        val a = Phone()
        a.add("Visa")
        server.losesNextAnswer = true

        assertEquals(SyncOutcome.Failed(SyncProblem.OFFLINE), a.sync())
        a.synced()

        assertEquals(listOf("Visa"), a.tasks().map { it.title })
        assertEquals(SyncOutcome.Done(0, 0), a.sync())
        assertEquals(emptyList(), a.logger.entries)
    }

    @Test
    fun aChangeDuringThePushGoesWithTheNextOne() = runTest {
        val a = Phone()
        val id = a.add("Visa")
        server.beforeNextPush = { a.edit(id, MORNING + 1.hours) { it.copy(title = "Newer") } }
        a.synced()

        assertEquals("Newer", a.task(id).title)
        assertEquals(SyncOutcome.Done(received = 0, sent = 1), a.sync())
    }

    @Test
    fun manyRowsGoInSeveralPushes() = runTest {
        val a = Phone()
        repeat(1200) { a.database.taskDao().save(a.exampleTask("t$it")) }
        a.synced()
        val b = Phone()
        b.synced()

        assertEquals(3, server.revision)
        assertEquals(1200, b.database.syncDao().tasks().size)
    }

    private fun Phone.exampleTask(id: String) = Task(
        TaskId(id),
        "Task $id of ${phones.indexOf(this)}",
        Tier.SIDE,
        Rank("i"),
        createdAt = MORNING
    ).toEntity(MORNING)

    @Test
    fun anOlderAppStopsAndLosesNothing() = runTest {
        val a = Phone()
        val id = a.add("Visa")
        a.synced()
        val key = RowKey(TASK, id.value)
        val body = server.rows.getValue(key)
        server.put(key, JsonObject(body + ("tier" to JsonPrimitive("LEGENDARY"))))
        a.add("Mine")

        assertEquals(SyncOutcome.Failed(SyncProblem.APP_TOO_OLD), a.sync())
        assertEquals(SyncOutcome.Failed(SyncProblem.APP_TOO_OLD), a.sync())
        assertEquals(setOf("Visa", "Mine"), a.tasks().map { it.title }.toSet())
        assertEquals("LEGENDARY", (server.rows.getValue(key)["tier"] as JsonPrimitive).content)

        server.put(RowKey("habit", "h"), JsonObject(emptyMap()))
        server.put(key, body)
        assertEquals(SyncOutcome.Failed(SyncProblem.APP_TOO_OLD), a.sync())
    }

    @Test
    fun aFieldOfANewerAppIsSentBackUntouched() = runTest {
        val a = Phone()
        val id = a.add("Visa")
        a.synced()
        val key = RowKey(TASK, id.value)
        server.put(key, JsonObject(server.rows.getValue(key) + ("color" to JsonPrimitive("red"))))
        a.synced()

        a.edit(id, MORNING + 1.hours) { it.copy(title = "New") }
        a.synced()

        assertEquals(JsonPrimitive("red"), server.rows.getValue(key)["color"])
        assertEquals(JsonPrimitive("New"), server.rows.getValue(key)["title"])
    }

    @Test
    fun aServerThatLostItsDataGetsItBack() = runTest {
        val a = Phone()
        a.add("Visa")
        a.synced()
        server.loseEverything()

        a.synced()

        val b = Phone()
        b.synced()
        assertEquals(a.tasks(), b.tasks())
    }

    @Test
    fun anotherAccountGetsTheTasksOfThisPhone() = runTest {
        val a = Phone()
        a.add("Visa")
        a.synced()
        val sent = server.rows
        server.loseEverything()

        assertTrue(a.sync("somebody else") is SyncOutcome.Done)

        assertEquals(sent, server.rows)
    }

    @Test
    fun ownSettingsStayWhenTheOtherPhoneChangedNone() = runTest {
        val a = Phone()
        a.synced()
        val b = Phone()
        b.settings.update { it.copy(theme = ThemeMode.LIGHT) }
        b.settings.update { it.copy(shareUsage = false) }

        listOf(b, a).forEach { it.synced() }

        assertEquals(ThemeMode.LIGHT, a.settings.settings.value.theme)
        assertEquals(ThemeMode.LIGHT, b.settings.settings.value.theme)
        assertTrue(a.settings.settings.value.shareUsage, "Each phone asks for this by itself")
    }

    @Test
    fun settingsThatCannotBeSavedAreTriedAgain() = runTest {
        val a = Phone()
        a.settings.update { it.copy(theme = ThemeMode.LIGHT) }
        a.add("Visa")
        a.synced()
        val b = Phone()
        b.settings.isFull = true

        assertEquals(SyncOutcome.Failed(SyncProblem.OTHER), b.sync())
        assertEquals(emptyList(), b.tasks())
        assertNull(b.database.syncDao().bases().firstOrNull())

        b.settings.isFull = false
        b.synced()
        assertEquals(ThemeMode.LIGHT, b.settings.settings.value.theme)
        assertEquals(1, b.tasks().size)
    }
}

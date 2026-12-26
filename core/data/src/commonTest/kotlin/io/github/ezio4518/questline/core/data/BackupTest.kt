package io.github.ezio4518.questline.core.data

import androidx.room3.Room
import io.github.ezio4518.questline.core.model.DayRecord
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.NewTask
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.sync.Account
import io.github.ezio4518.questline.core.sync.Backend
import io.github.ezio4518.questline.core.sync.Session
import io.github.ezio4518.questline.core.sync.Supabase
import io.github.ezio4518.questline.core.sync.SyncEngine
import io.github.ezio4518.questline.core.sync.SyncOutcome
import io.github.ezio4518.questline.core.sync.SyncProblem
import io.github.ezio4518.questline.core.sync.User
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.FakeSyncServer
import io.github.ezio4518.questline.core.testing.InMemorySessionStore
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.RecordingLogger
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

private val TODAY = LocalDate(2026, 12, 25)
private val MORNING = Instant.parse("2026-12-25T08:00:00Z")
private val LOGIN = Session("me", "a@b.c", "access", "refresh", MORNING + 900.days)

class BackupTest {
    private val server = FakeSyncServer()
    private val databases = mutableListOf<QuestlineDatabase>()

    private inner class Phone(scope: CoroutineScope, session: Session? = LOGIN) {
        val clock = FakeClock(MORNING)
        val settings = InMemorySettingsRepository()
        val sessions = InMemorySessionStore(session)
        private val database =
            Room.inMemoryDatabaseBuilder<QuestlineDatabase>().open().also { databases += it }
        val storage = Storage(database, settings)
        val quests = testQuests(storage.tasks, scope, clock, settings = settings)
        private val account = Account(Supabase(Backend("https://quest.test", "")), sessions, clock)
        private val engine = SyncEngine({ server }, storage.sync, RecordingLogger())
        val backup = Backup(account, engine, quests, scope, clock)
        val changes = OwnChanges(storage.tasks, settings, storage.sync, backup)

        suspend fun add(title: String, tier: Tier = Tier.SIDE): TaskId {
            quests.send(Command.Add(NewTask(TaskDetails(title), TODAY, tier)))
            return tasks().first { it.title == title }.id
        }

        suspend fun tasks() = storage.tasks.state.first().tasks

        suspend fun state() = backup.state.first()
    }

    @AfterTest
    fun close() = databases.forEach { it.close() }

    @Test
    fun withoutALoginNothingIsSent() = runTest {
        val phone = Phone(backgroundScope, session = null)
        phone.add("Visa")

        assertNull(phone.backup.sync())
        assertEquals(BackupState(), phone.state())
        assertEquals(emptyMap(), server.rows)
    }

    @Test
    fun aSyncIsRememberedWithItsTimeAndItsProblem() = runTest {
        val phone = Phone(backgroundScope)
        phone.add("Visa")
        assertEquals(BackupState(User("me", "a@b.c")), phone.state())

        phone.backup.sync()
        assertEquals(BackupState(User("me", "a@b.c"), syncedAt = MORNING), phone.state())

        server.problem = SyncProblem.OFFLINE
        phone.clock.instant += 1.days
        phone.backup.sync()
        val offline = phone.state()
        assertEquals(MORNING, offline.syncedAt)
        assertEquals(SyncProblem.OFFLINE, offline.problem)

        server.problem = null
        phone.backup.sync()
        assertNull(phone.state().problem)
    }

    @Test
    fun aLoginThatIsOverSaysSo() = runTest {
        val phone = Phone(backgroundScope, LOGIN.copy(isOver = true))

        assertEquals(SyncProblem.SIGNED_OUT, phone.state().problem)
        assertEquals(false, phone.backup.isOn.first())
    }

    @Test
    fun aTaskFromYesterdayThatComesInIsOnToday() = runTest {
        val (old, new) = Phone(backgroundScope) to Phone(backgroundScope)
        val id = old.add("Visa")
        old.backup.sync()
        new.clock.instant += 1.days
        new.quests.send(Command.OpenApp)

        new.backup.sync()

        val task = new.tasks().single { it.id == id }
        assertEquals(TODAY + DatePeriod(days = 1), task.plannedDate)
    }

    @Test
    fun theDayWaitsForTheServerButNotForLong() = runTest {
        val phone = Phone(backgroundScope)
        phone.add("Visa")
        val answer = CompletableDeferred<Unit>()
        server.beforeNextPush = { answer.await() }

        phone.backup.syncBeforeTheDay()
        assertTrue(phone.state().isRunning)
        assertEquals(emptyMap(), server.rows)

        answer.complete(Unit)
        assertTrue(phone.backup.sync() is SyncOutcome.Done)
        assertEquals(1, server.rows.keys.count { it.kind == TASK })
        assertEquals(false, phone.state().isRunning)
    }

    @Test
    fun aNewPhoneGoesOnWhereTheOldOneStopped() = runTest {
        val (old, new) = Phone(backgroundScope) to Phone(backgroundScope)
        old.quests.send(Command.OpenApp)
        old.quests.send(Command.Complete(old.add("Visa", Tier.MAIN)))
        old.add("Gym")
        old.backup.sync()
        new.clock.instant += 3.days
        new.quests.send(Command.OpenApp)

        new.backup.sync()
        new.quests.send(Command.OpenApp)

        val state = new.storage.tasks.state.first()
        assertEquals(TODAY + DatePeriod(days = 3), state.day.lastRolloverDate)
        assertEquals(listOf(DayRecord(TODAY, mainTotal = 1, mainDone = 1)), state.records)
        assertEquals(
            TODAY + DatePeriod(days = 3),
            new.tasks().single {
                it.title == "Gym"
            }.plannedDate
        )
    }

    @Test
    fun anErasedPhoneIsEmptyAndTheBackupIsNot() = runTest {
        val phone = Phone(backgroundScope)
        val id = phone.add("Visa")
        phone.quests.send(Command.AddItem(id, "Photos"))
        phone.quests.send(Command.Push(id, confirmed = true))
        phone.quests.send(Command.OpenApp)
        phone.backup.sync()
        val saved = server.rows

        phone.storage.erase()

        assertEquals(emptyList(), phone.tasks())
        assertEquals(saved, server.rows)
        phone.quests.send(Command.OpenApp)
        phone.backup.sync()
        assertEquals("Visa", phone.tasks().single().title)
        assertEquals(1, phone.quests.pushHistory(id).first().size)
        assertEquals(saved.keys, server.rows.keys)
    }

    // The database works on real threads, which the virtual time of runTest doesn't wait for.
    @Test
    fun onlyOwnChangesAskForASync() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        val (mine, other) = Phone(scope) to Phone(scope)
        mine.backup.sync()
        var asked = CompletableDeferred<Unit>()
        val follow = scope.launch { mine.changes.follow { asked.complete(Unit) } }

        other.add("From the other phone")
        other.backup.sync()
        mine.backup.sync()
        assertNull(withTimeoutOrNull(WAIT_MS) { asked.await() })

        mine.add("Visa")
        withTimeout(WAIT_MS) { asked.await() }
        mine.backup.sync()

        asked = CompletableDeferred()
        mine.settings.update { it.copy(theme = ThemeMode.LIGHT) }
        withTimeout(WAIT_MS) { asked.await() }
        follow.cancel()
        scope.coroutineContext[Job]!!.cancel()
    }

    private companion object {
        /** Longer than the pause after a change. */
        const val WAIT_MS = 7_000L
    }
}

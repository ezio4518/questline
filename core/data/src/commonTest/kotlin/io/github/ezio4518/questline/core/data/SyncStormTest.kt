package io.github.ezio4518.questline.core.data

import androidx.room3.Room
import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.NewTask
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.RuleContext
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.sync.SyncEngine
import io.github.ezio4518.questline.core.sync.SyncOutcome
import io.github.ezio4518.questline.core.sync.SyncProblem
import io.github.ezio4518.questline.core.testing.FakeSyncServer
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.RecordingLogger
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

/** Three phones do anything in any order, offline for a while, and must end up the same. */
class SyncStormTest {
    private class Phone(server: FakeSyncServer) {
        val settings = InMemorySettingsRepository()
        val database = Room.inMemoryDatabaseBuilder<QuestlineDatabase>().open()
        val repository = RoomTaskRepository(database)
        val store = RoomSyncStore(database, settings)
        val logger = RecordingLogger()
        val engine = SyncEngine({ server }, store, logger)

        suspend fun everything(): Set<Any> = syncedTables(database, settings)
            .flatMap { table -> table.bodies().map { (id, body) -> Triple(table.kind, id, body) } }
            .toSet()
    }

    private class Storm(private val random: Random) {
        val server = FakeSyncServer()
        val phones = List(3) { Phone(server) }
        private var now = Instant.parse("2026-12-25T08:00:00Z")
        private var ids = 0

        suspend fun step() {
            now += random.nextInt(1, 600).minutes
            val phone = phones.random(random)
            when (random.nextInt(12)) {
                0, 1, 2 -> sync(phone)
                3 -> phone.send(Command.OpenApp)
                4 -> phone.settings.update {
                    it.copy(
                        theme = ThemeMode.entries.random(random),
                        wallpaperColors = random.nextBoolean()
                    )
                }

                else -> phone.send(anything(phone))
            }
        }

        private suspend fun sync(phone: Phone) {
            server.beforeNextPush = null
            when (random.nextInt(5)) {
                0 -> server.losesNextAnswer = true
                1 -> server.beforeNextPush = { (phones - phone).random(random).engine.sync("me") }
            }
            val outcome = phone.engine.sync("me")
            check(
                outcome is SyncOutcome.Done || outcome == SyncOutcome.Failed(SyncProblem.OFFLINE)
            ) {
                "$outcome ${phone.logger.entries.last().cause?.stackTraceToString()}"
            }
        }

        private suspend fun Phone.send(command: Command) {
            val today = Now(now, TimeZone.UTC, LocalTime(4, 0))
            repository.run(command, Settings(), RuleContext(today) { "id${ids++}" })
        }

        private suspend fun anything(phone: Phone): Command {
            val state = phone.repository.state.first()
            val today = Now(now, TimeZone.UTC, LocalTime(4, 0)).today
            val task = state.tasks.randomOrNull(random)
            val item = state.checklist.randomOrNull(random)
            if (task == null || random.nextInt(4) == 0) {
                val repeat = RepeatRule(setOf(DayOfWeek.entries.random(random))).takeIf {
                    random.nextInt(4) ==
                        0
                }
                val details = TaskDetails("Task ${ids++}", repeatRule = repeat)
                return Command.Add(NewTask(details, today, Tier.entries.random(random)))
            }
            return listOfNotNull(
                Command.Complete(task.id),
                Command.Push(task.id, confirmed = true),
                Command.PickDate(task.id, today + DatePeriod(days = random.nextInt(4))),
                Command.SendToVault(task.id),
                Command.Move(task.id, Tier.entries.random(random), below = null),
                Command.Edit(task.id) { it.copy(title = "Title ${ids++}") },
                Command.Edit(task.id) { it.copy(notes = "Notes ${ids++}") },
                Command.AddItem(task.id, "Item ${ids++}"),
                item?.let { Command.TickItem(it.id, !it.done) },
                Command.Reopen(task.id),
                Command.LetGo(task.id),
                Command.Delete(task.id)
            ).random(random)
        }

        suspend fun calm() {
            server.losesNextAnswer = false
            server.beforeNextPush = null
            repeat(3) { phones.forEach { sync(it) } }
            server.losesNextAnswer = false
            server.beforeNextPush = null
            repeat(2) { phones.forEach { it.engine.sync("me") } }
        }
    }

    @Test
    fun allPhonesEndUpTheSame() = runTest {
        repeat(STORMS) { seed ->
            val storm = Storm(Random(seed))
            repeat(STEPS) { storm.step() }
            storm.calm()

            val first = storm.phones.first().everything()
            for (phone in storm.phones) {
                val other = phone.everything()
                assertEquals(first - other, other - first, "seed $seed")
                assertEquals(emptyList(), phone.store.changes(), "seed $seed")
                phone.readsWithoutAnError()
                phone.database.close()
            }
        }
    }

    private suspend fun Phone.readsWithoutAnError() {
        val tasks: List<Task> = database.syncDao().tasks().map { it.toModel() }
        val open = tasks.filter { it.status == TaskStatus.Open }
        assertEquals(open.size, open.map { it.id }.toSet().size)
    }

    private companion object {
        const val STORMS = 100
        const val STEPS = 60
    }
}

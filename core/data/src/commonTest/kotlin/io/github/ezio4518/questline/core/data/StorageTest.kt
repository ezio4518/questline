package io.github.ezio4518.questline.core.data

import androidx.room3.Room
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.RuleContext
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private val NOON = Instant.parse("2026-12-24T12:00:00Z")

class StorageTest {
    private val database = Room.inMemoryDatabaseBuilder<QuestlineDatabase>().open()
    private val storage = Storage(database, InMemorySettingsRepository())
    private var ids = 0

    @AfterTest
    fun close() = database.close()

    private suspend fun send(command: Command) {
        val now = Now(NOON, TimeZone.UTC, Settings().dayBoundary)
        storage.tasks.run(command, Settings(), RuleContext(now) { "id${ids++}" })
    }

    private suspend fun add(title: String) {
        val today = Now(NOON, TimeZone.UTC, Settings().dayBoundary).today
        send(Command.Add(parseQuickAdd(title, today).toNewTask()))
    }

    private suspend fun idOf(title: String) =
        storage.tasks.state.first().tasks.single { it.title == title }.id

    private fun JsonObject.rows(kind: String) = getValue(kind).jsonArray.map { it.jsonObject }

    @Test
    fun theFileHasEveryRowThatIsNotDeleted() = runTest {
        send(Command.OpenApp)
        add("Gym")
        add("Old plan")
        send(Command.Push(idOf("Gym")))
        send(Command.Delete(idOf("Old plan")))

        val file = Json.parseToJsonElement(storage.asJson(NOON)).jsonObject

        assertEquals("1", file.getValue("format").jsonPrimitive.content)
        assertEquals("2026-12-24T12:00:00Z", file.getValue("exportedAt").jsonPrimitive.content)
        assertEquals(
            listOf("Gym"),
            file.rows("task").map { it.getValue("title").jsonPrimitive.content }
        )
        assertEquals(1, file.rows("push_event").size)
        assertEquals(1, file.rows("settings").size)
        assertEquals(listOf("Gym"), storage.allTasks().map { it.title })
    }
}

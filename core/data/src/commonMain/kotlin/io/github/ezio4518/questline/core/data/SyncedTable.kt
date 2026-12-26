package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.sync.MergeRules
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * One kind of row that the sync carries.
 *
 * @property kind its name on the server, so it can never change.
 * @property firstBase stands in for the last synced version while there is none.
 */
internal class SyncedTable<T : Any>(
    val kind: String,
    private val serializer: KSerializer<T>,
    private val rows: Rows<T>,
    val rules: MergeRules,
    val firstBase: JsonObject? = null
) {
    /** @property check throws when the app can't use a row. */
    class Rows<T>(
        val all: suspend () -> List<T>,
        val id: (T) -> String,
        val save: suspend (T) -> Unit,
        val check: (T) -> Unit
    )

    suspend fun bodies(): Map<String, JsonObject> =
        rows.all().associate { rows.id(it) to json.encodeToJsonElement(serializer, it).jsonObject }

    /** Reads [body] now, and returns what saves it. */
    fun saving(body: JsonObject): suspend () -> Unit {
        val row = json.decodeFromJsonElement(serializer, body).also(rows.check)
        return { rows.save(row) }
    }

    private companion object {
        val json = Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }
    }
}

internal const val TASK = "task"
internal const val PUSH_EVENT = "push_event"
internal const val DAY_STATE = "day_state"

/** What decides about the place of a task. A rollover and the user can both change it. */
internal val PLACE = setOf(
    "plannedDate",
    "tier",
    "rank",
    "pushCount",
    "needsDecision",
    "overdue",
    "untouchedDays"
)

/** Parents before children, because the server and the other phones get them in this order. */
internal fun syncedTables(
    database: QuestlineDatabase,
    settings: SettingsRepository
): List<SyncedTable<*>> {
    val sync = database.syncDao()
    val tasks = database.taskDao()
    val days = database.dayDao()
    return listOf(
        SyncedTable(
            TASK,
            TaskEntity.serializer(),
            SyncedTable.Rows({ sync.tasks().map { it.withoutText() } }, { it.id }, tasks::save) {
                it.toModel()
            },
            MergeRules(listOf(PLACE, setOf("status", "outcome", "closedAt")), ::isMineLater)
        ),
        SyncedTable(
            "checklist_item",
            ChecklistItemEntity.serializer(),
            SyncedTable.Rows({ sync.items().map { it.withoutText() } }, { it.id }, tasks::save) {
                it.toModel()
            },
            MergeRules(mineWins = ::isMineLater)
        ),
        SyncedTable(
            PUSH_EVENT,
            PushEventEntity.serializer(),
            SyncedTable.Rows(sync::pushes, { it.id }, tasks::save) { it.toModel() },
            MergeRules()
        ),
        SyncedTable(
            "day_record",
            DayRecordEntity.serializer(),
            SyncedTable.Rows(days::records, { it.date.toString() }, days::save) { it.toModel() },
            MergeRules(listOf(setOf("mainTotal", "mainDone")))
        ),
        SyncedTable(
            DAY_STATE,
            DayStateEntity.serializer(),
            SyncedTable.Rows({
                listOfNotNull(days.state())
            }, { ONLY }, days::save) { it.toModel() },
            MergeRules(mineWins = ::isMineLaterDay)
        ),
        settingsTable(settings)
    )
}

private const val ONLY = "only"

private fun settingsTable(settings: SettingsRepository) = SyncedTable(
    "settings",
    SyncedSettings.serializer(),
    SyncedTable.Rows(
        all = { listOf(settings.settings.first().toSynced()) },
        id = { ONLY },
        save = { synced ->
            check(settings.update { it.with(synced) }) { "The settings were not saved" }
        },
        check = { AppSettings().with(it) }
    ),
    MergeRules(),
    // Settings that nobody touched on a new phone must not count as an own change.
    firstBase = Json.encodeToJsonElement(SyncedSettings.serializer(), AppSettings().toSynced())
        .jsonObject
)

private const val DELETED_TITLE = "Deleted"

/** What the user deleted doesn't stay readable on the server. */
private fun TaskEntity.withoutText() =
    if (deletedAt == null) this else copy(title = DELETED_TITLE, notes = null)

private fun ChecklistItemEntity.withoutText() =
    if (deletedAt == null) this else copy(title = DELETED_TITLE)

// The parameters are the ones that MergeRules asks for.
@Suppress("UnusedParameter")
private fun isMineLater(group: Set<String>, mine: JsonObject, theirs: JsonObject): Boolean =
    mine.updatedAt() > theirs.updatedAt()

private fun JsonObject.updatedAt(): Instant =
    Instant.parse(getValue("updatedAt").jsonPrimitive.content)

/** "null" is text here and sorts after every date, so it is asked for by itself. */
private fun isMineLaterDay(group: Set<String>, mine: JsonObject, theirs: JsonObject): Boolean {
    val field = group.single()
    fun day(row: JsonObject) = row[field]?.jsonPrimitive?.takeIf { it.isString }?.content.orEmpty()
    return day(mine) > day(theirs)
}

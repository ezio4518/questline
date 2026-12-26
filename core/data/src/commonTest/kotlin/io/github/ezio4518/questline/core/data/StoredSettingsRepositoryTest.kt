package io.github.ezio4518.questline.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.ezio4518.questline.core.logging.LogEntry
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarSettings
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.HandleColor
import io.github.ezio4518.questline.core.model.HandleSettings
import io.github.ezio4518.questline.core.model.Intro
import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.model.PanelSettings
import io.github.ezio4518.questline.core.model.PanelSide
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.model.WordingMode
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import okio.FileSystem
import okio.SYSTEM

private val CHANGED = AppSettings(
    rules = Settings(
        dayBoundary = LocalTime(5, 30),
        wake = LocalTime(6, 0),
        sleep = LocalTime(0, 15),
        mainQuestCap = 7,
        escalation = false,
        autoRollover = false
    ),
    theme = ThemeMode.SYSTEM,
    wallpaperColors = false,
    wording = WordingMode.CLASSIC,
    shareUsage = false,
    intro = Intro.OPEN,
    panel = PanelSettings(
        isOn = true,
        handle = HandleSettings(PanelSide.LEFT, 60, 80, 30, 6, 90, HandleColor.GREY),
        hideWithKeyboard = false,
        hideInFullScreen = false,
        isOffered = false
    ),
    calendar = CalendarSettings(
        isOn = true,
        chosen = setOf(CalendarId("me/family")),
        isOffered = false,
        asked = setOf(EventId("7"))
    ),
    mutedNotices = setOf(NoticeKind.LOCK_IN, NoticeKind.WRAP_UP)
)

class StoredSettingsRepositoryTest {
    private val file =
        FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "${Uuid.random()}.preferences_pb"
    private val logged = mutableListOf<LogEntry>()
    private val logger = object : Logger {
        override fun log(entry: LogEntry) {
            logged += entry
        }
    }

    @AfterTest
    fun deleteTheFile() = FileSystem.SYSTEM.delete(file, mustExist = false)

    /** One start of the app. DataStore allows only one open copy of a file at a time. */
    private suspend fun start(use: suspend (DataStore<Preferences>) -> Unit) {
        val job = Job()
        val scope = CoroutineScope(Dispatchers.Default + job)
        use(PreferenceDataStoreFactory.createWithPath(scope = scope) { file })
        job.cancelAndJoin()
    }

    private fun repository(store: DataStore<Preferences>) = StoredSettingsRepository(store, logger)

    @Test
    fun aNewAppHasTheDefaults() = runTest {
        start { assertEquals(AppSettings(), repository(it).settings.first()) }
    }

    @Test
    fun everySettingIsStillThereAfterARestart() = runTest {
        start { assertTrue(repository(it).update { CHANGED }) }

        start { assertEquals(CHANGED, repository(it).settings.first()) }
    }

    @Test
    fun quickChangesDoNotUndoEachOther() = runTest {
        start { store ->
            val repository = repository(store)
            coroutineScope {
                launch { repository.update { it.copy(theme = ThemeMode.LIGHT) } }
                launch { repository.update { it.copy(wording = WordingMode.CLASSIC) } }
            }

            assertEquals(
                AppSettings(theme = ThemeMode.LIGHT, wording = WordingMode.CLASSIC),
                repository.settings.first()
            )
        }
    }

    @Test
    fun unknownValuesBecomeTheDefaults() = runTest {
        start { store ->
            store.edit {
                it[stringPreferencesKey("day_boundary")] = "4 o'clock"
                it[intPreferencesKey("main_quest_cap")] = 99
                it[stringPreferencesKey("theme")] = "SEPIA"
                it[intPreferencesKey("handle_position")] = 0
                it[stringPreferencesKey("handle_side")] = "TOP"
                it[stringSetPreferencesKey("muted_notices")] = setOf("LOCK_IN", "WEATHER")
            }

            assertEquals(
                AppSettings(
                    rules = Settings(mainQuestCap = Settings.MAX_MAIN_QUEST_CAP),
                    panel = PanelSettings(handle = HandleSettings(position = 15)),
                    // Off, because the file is from before there was such a kind.
                    mutedNotices = setOf(NoticeKind.LOCK_IN, NoticeKind.EVENT_SOON)
                ),
                repository(store).settings.first()
            )
        }
    }

    @Test
    fun aFileThatCanNotBeReadIsReported() = runTest {
        val broken = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("no") }

            override suspend fun updateData(
                transform: suspend (t: Preferences) -> Preferences
            ): Preferences = throw IOException("no")
        }

        assertEquals(AppSettings(), repository(broken).settings.first())
        assertFalse(repository(broken).update { CHANGED })
        assertEquals(2, logged.size)
    }
}

package io.github.ezio4518.questline

import androidx.test.platform.app.InstrumentationRegistry
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.data.openStorage
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.NewTask
import io.github.ezio4518.questline.core.rules.Now
import io.github.ezio4518.questline.core.rules.RuleContext
import io.github.ezio4518.questline.core.rules.TaskDetails
import java.util.UUID
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** The database file on a real Android, with the SQLite that ships inside the app. */
class TaskRepositoryOnPhoneTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    @After
    fun startEmpty() {
        context.deleteDatabase(FILE)
    }

    @Test
    fun aTaskIsStillThereWhenTheDatabaseIsOpenedAgain() = runBlocking {
        val title = "Task ${UUID.randomUUID()}"
        val now = Now(Clock.System.now(), TimeZone.currentSystemDefault(), Settings().dayBoundary)
        val rules = RuleContext(now) { UUID.randomUUID().toString() }

        val settings = InMemorySettings()
        openStorage(context, settings, FILE).tasks.run(
            Command.Add(NewTask(TaskDetails(title), now.today)),
            Settings(),
            rules
        )

        val tasks = openStorage(context, settings, FILE).tasks.state.first().tasks
        assertEquals(1, tasks.count { it.title == title })
    }

    private class InMemorySettings : SettingsRepository {
        override val settings = flowOf(AppSettings())

        override suspend fun update(change: (AppSettings) -> AppSettings) = false
    }

    private companion object {
        /** Not the file of the app, which is open while this runs. */
        const val FILE = "test.db"
    }
}

package io.github.ezio4518.questline

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.espresso.Espresso.pressBack
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.TaskRepository
import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.SaveDay
import io.github.ezio4518.questline.feature.rituals.OpenRitual
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext

/** The rituals above the tabs. When Today offers them is for the tests of the rules. */
class RitualFlowTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    @Before
    fun waitForTheTasks() = app.waitForText("Submit visa form")

    private fun open(ritual: Ritual) = app.runOnUiThread {
        ViewModelProvider(app.activity)[OpenRitual::class.java].show(ritual)
    }

    private fun day(): DayState =
        runBlocking { GlobalContext.get().get<Quests>().snapshots.first().state.day }

    @Test
    fun goingBackFromLockInChangesNothing() {
        open(Ritual.LOCK_IN)
        app.waitForText("Let's go")
        app.turnThePhone()
        app.waitForText("Let's go")

        pressBack()

        app.waitForText("Add a quest…")
        assertNull(day().lastLockInDate)
    }

    @Test
    fun wrapUpEndsOnToday() {
        open(Ritual.WRAP_UP)
        app.waitForText("Still open")
        app.onNodeWithText("Done for today").performClick()

        app.waitForText("Add a quest…")
        app.waitUntil { day().lastWrapUpDate != null }
    }

    @Test
    fun afterDaysAwayCatchUpOpensByItself() {
        comeBackAfterDaysAway()
        app.waitForText("Catch-up")
        app.onNodeWithText("Send all to The Vault").performClick()

        app.waitForText("Moved to The Vault")
        app.onNodeWithText("Undo").performClick()
        app.waitForText("Gym")
        app.onNodeWithText("Add a quest…").assertIsDisplayed()
    }

    private fun comeBackAfterDaysAway() = runBlocking {
        val koin = GlobalContext.get()
        val before = koin.get<Quests>().today().minus(4, DateTimeUnit.DAY)
        data.changeTo("Gym") { copy(plannedDate = before) }
        val day = DayState(lastRolloverDate = before, lastActiveDate = before)
        koin.get<TaskRepository>().save(listOf(SaveDay(day)), Clock.System.now())
        koin.get<Quests>().send(Command.OpenApp)
    }
}

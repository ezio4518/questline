package io.github.ezio4518.questline

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.espresso.Espresso.pressBack
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.feature.rituals.OpenRitual
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
}

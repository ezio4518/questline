package io.github.ezio4518.questline

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso
import io.github.ezio4518.questline.core.model.Tier
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The tabs, and settings that change the rest of the app. */
class NavigationFlowTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    @Before
    fun waitForTheTasks() = app.waitForText("Submit visa form")

    private fun open(tab: String) = app.onNode(hasText(tab) and hasClickAction()).performClick()

    @Test
    fun backLeadsToTodayAndThenOut() {
        open("Settings")
        app.waitForText("Behaviour")

        Espresso.pressBack()
        app.waitForText("Submit visa form")

        Espresso.pressBackUnconditionally()
        app.waitUntil(5_000) { app.activityRule.scenario.state != Lifecycle.State.RESUMED }
        assertNotEquals(Lifecycle.State.RESUMED, app.activityRule.scenario.state)
    }

    @Test
    fun theTabIsStillOpenAfterThePhoneIsTurned() {
        open("Settings")
        app.waitForText("Behaviour")

        app.turnThePhone()

        app.onNode(hasText("Settings") and hasClickAction()).assertIsSelected()
    }

    @Test
    fun aLowerLimitWarnsOnToday() {
        open("Settings")
        app.waitForText("Main Quest limit")
        repeat(3) {
            app.onNode(hasContentDescription("Fewer")).performClick()
            app.waitForIdle()
        }
        app.waitForText("3")
        data.changeTo("Order protein") { copy(tier = Tier.MAIN) }

        open("Today")
        app.waitForText("Main Quest is stacked. Cut one?")
    }

    @Test
    fun theOtherWordingChangesEveryScreen() {
        open("Settings")
        app.waitForText("Behaviour")
        app.onNodeWithText("Classic").performScrollTo().performClick()

        open("Today")
        app.waitForText("Must do")
    }

    @Test
    fun aSwitchStaysOffAfterAVisitToToday() {
        open("Settings")
        app.waitForText("Behaviour")
        val rollover = app.onNodeWithText("Automatic rollover").performScrollTo()
        rollover.assertIsOn().performClick()
        app.waitForIdle()

        open("Today")
        open("Settings")
        app.onNodeWithText("Automatic rollover").assertIsOff()
    }

    @Test
    fun aNewTimeShowsUp() {
        open("Settings")
        app.waitForText("Day starts at")
        app.onNodeWithText("Day starts at").performClick()
        app.onNodeWithText("PM").performClick()
        app.onNodeWithText("Done").performClick()

        app.waitForText("4:00 pm")
    }

    @Test
    fun aVaultTaskIsFoundAndSwipedIntoToday() {
        data.changeTo("Order protein") { copy(plannedDate = null) }
        data.changeTo("Gym") { copy(plannedDate = null) }
        open("The Vault")
        app.waitForText("Order protein")

        app.onNodeWithText("Search").performTextInput("PROT")
        app.waitUntil(5_000) { app.onAllNodesWithText("Gym").fetchSemanticsNodes().isEmpty() }
        app.onNodeWithText("Order protein").performTouchInput { swipeRight() }
        app.waitForText("Nothing found for “PROT”")

        open("Today")
        app.waitForText("Order protein")
    }

    @Test
    fun aTaskForTomorrowIsInUpcoming() {
        open("Upcoming")
        app.waitForText("Tomorrow")
        data.changeTo("Gym") { copy(plannedDate = plannedDate?.plus(1, DateTimeUnit.DAY)) }

        app.waitForText("Gym")
    }
}

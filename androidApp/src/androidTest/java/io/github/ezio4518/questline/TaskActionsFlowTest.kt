package io.github.ezio4518.questline

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.espresso.Espresso
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val VISA = "Submit visa form"

/** Swipes, the menu, Undo and the questions in the real app. */
class TaskActionsFlowTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    @Before
    fun waitForTheTasks() = app.waitForText(VISA)

    /** The row and not the same title inside a sheet. */
    private fun row(title: String) = app.onNode(
        hasText(title) and SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState)
    )

    /** What TalkBack offers for a row, which is the same list as the menu. */
    private fun choose(title: String, action: String) {
        val actions = row(title).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        app.runOnUiThread { actions.single { it.label == action }.action() }
    }

    @Test
    fun aSwipeToTheRightTicksAndUndoTakesItBack() {
        row(VISA).performTouchInput { swipeRight() }
        app.waitForText("2 of 4 main quests done")
        app.waitForText("Back to back W's 💪")

        app.onNodeWithText("Undo").performClick()
        app.waitForText("1 of 4 main quests done")
    }

    @Test
    fun aSwipeToTheLeftAsksBeforeAMainQuestIsPushed() {
        val place = row(VISA).getUnclippedBoundsInRoot()
        row(VISA).performTouchInput { swipeLeft(durationMillis = 1_000) }
        app.waitForText("This was a Main Quest. Push to tomorrow?")
        app.onNodeWithText("Keep").performClick()
        app.waitForText("1 of 4 main quests done")
        assertEquals(place, row(VISA).getUnclippedBoundsInRoot())

        row(VISA).performTouchInput { swipeLeft() }
        app.waitForText("This was a Main Quest. Push to tomorrow?")
        app.onNodeWithText("Push").performClick()
        app.waitForText("1 of 3 main quests done")
        app.waitForText("↻1 Snoozed 😴")
    }

    @Test
    fun theBackGestureDoesNotCloseFinalBoss() {
        data.changeTo(VISA) { copy(pushCount = 2) }
        app.waitUntil(5_000) {
            app.onAllNodes(
                hasContentDescription("Pushed 2 times")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        row(VISA).performTouchInput { swipeLeft() }
        app.waitForText("Final Boss: this one's been dodged 3 times")

        Espresso.pressBack()
        app.waitForIdle()
        app.onNodeWithText("Final Boss: this one's been dodged 3 times").assertIsDisplayed()

        app.onNodeWithText("Do it today").performClick()
        app.waitUntil(5_000) { app.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
        row(VISA).assertIsDisplayed()
    }

    @Test
    fun theCalendarClosesWithNoChange() {
        choose(VISA, "Pick a date")
        app.waitForText("Cancel")
        app.onNodeWithText("Cancel").performClick()
        row(VISA).assertIsDisplayed()
    }

    @Test
    fun aDeletedTaskComesBackWithUndo() {
        choose(VISA, "Delete")
        app.waitForText("1 of 3 main quests done")

        app.onNodeWithText("Undo").performClick()
        app.waitForText("1 of 4 main quests done")
    }
}

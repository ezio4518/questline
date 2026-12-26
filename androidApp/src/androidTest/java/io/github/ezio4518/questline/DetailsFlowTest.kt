package io.github.ezio4518.questline

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The screen with everything about one task. */
class DetailsFlowTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    @Before
    fun openTheTask() {
        app.waitForText("Submit visa form")
        app.onNodeWithText("Submit visa form").performClick()
        app.waitForText("Planned for")
    }

    private fun choose(field: String, choice: String) {
        app.onNodeWithText(field).performScrollTo().performClick()
        app.onNode(hasText(choice) and hasAnyAncestor(isDialog())).performScrollTo().performClick()
        app.waitUntil(5_000) { app.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun aNewTitleIsInTheList() {
        app.onNodeWithText("Submit visa form").performClick()
        app.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))
            .performTextReplacement("Send visa form")
        app.onNodeWithText("Save").performClick()
        app.waitForText("Send visa form")

        // A keyboard that is still on its way takes the back key of the phone for itself.
        app.onNodeWithContentDescription("Back").performClick()

        app.waitForText("Plan the week")
        app.waitUntil(5_000) {
            app.onAllNodes(hasText("Send visa form")).fetchSemanticsNodes().size == 1
        }
    }

    @Test
    fun aRepeatIsChosenAndTakenBack() {
        choose("Repeat", "Weekdays")
        app.waitForText("Weekdays")

        choose("Weekdays", "None")
        app.waitUntil(5_000) {
            app.onAllNodes(hasText("Weekdays")).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun aStepIsAddedAndStaysTickedAfterThePhoneIsTurned() {
        val field = app.onNode(hasSetTextAction())
        field.performScrollTo().performTextInput("Print it")
        field.performImeAction()
        app.waitForText("Print it")
        app.onNodeWithText("Print it").performClick()

        app.turnThePhone()

        app.onNodeWithText("Print it").performScrollTo().assertIsOn()
    }

    @Test
    fun deletingClosesTheScreenAndUndoBringsTheTaskBack() {
        app.onNodeWithContentDescription("More").performClick()
        app.onNodeWithText("Delete").performClick()
        app.waitForText("Plan the week")
        app.waitForText("Deleted")

        app.onNodeWithText("Undo").performClick()

        app.waitForText("Submit visa form")
    }

    @Test
    fun aDoneTaskCanBeTakenBack() {
        app.onNode(hasText("Done") and hasClickAction()).performScrollTo().performClick()
        app.waitForText("Not done yet")

        app.onNodeWithText("Not done yet").performClick()

        app.waitForText("Push")
    }

    @Test
    fun theFieldForStepsStaysInViewWhileTheListGrows() {
        val field = app.onNode(hasSetTextAction())
        field.performScrollTo()
        for (step in 1..6) {
            field.performTextInput("Step $step")
            field.performImeAction()
            app.waitForText("Step $step")
        }

        app.waitForIdle()
        field.assertIsDisplayed()
    }
}

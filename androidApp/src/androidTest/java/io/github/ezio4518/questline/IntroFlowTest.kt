package io.github.ezio4518.questline

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.accessibility.disableAccessibilityChecks
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import org.junit.Rule
import org.junit.Test

/** The first start, without a permission and without an account. */
class IntroFlowTest {
    @get:Rule(order = 0)
    val data = SampleTasks(isNewUser = true)

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) = app.onNode(hasText(text) and hasClickAction()).performClick()

    private fun goToTheFirstTask() {
        app.waitForText("Start without an account")
        tap("Start without an account")
        app.waitForText("What matters, on top")
        tap("Skip")
        app.waitForText("Your day")
        tap("Next")
        app.waitForText("What your phone should allow")
        tap("Next")
        app.waitForText("What's the one thing you need to do today?")
    }

    @Test
    fun theFirstTaskIsOnToday() {
        goToTheFirstTask()
        app.onNode(hasSetTextAction()).performTextInput("Call the bank")
        tap("Start")

        app.waitForText("Call the bank")
        app.waitForText("Today")
        app.onNodeWithText("Turn on the edge panel").assertDoesNotExist()
    }

    @Test
    fun thePageStaysAfterATurnOfThePhoneAndBackLeadsToTheOneBefore() {
        app.waitForText("Start without an account")
        tap("Start without an account")
        app.waitForText("What matters, on top")
        tap("Next")
        app.waitForText("One swipe away")

        app.turnThePhone()
        app.waitForText("One swipe away")

        Espresso.pressBack()
        app.waitForText("What matters, on top")
    }

    @Test
    fun thePagesOpenAgainFromSettings() {
        goToTheFirstTask()
        Espresso.closeSoftKeyboard()
        tap("Skip")
        app.waitUntil(5_000) {
            app.onAllNodes(hasText("Settings") and hasClickAction())
                .fetchSemanticsNodes().isNotEmpty()
        }
        tap("Settings")
        app.waitForText("Behaviour")
        app.onNodeWithText("How Questline works").performScrollTo().performClick()
        app.waitForText("Start without an account")
    }

    @Test
    fun everyPageCanBeReadAndHit() {
        app.waitForText("Start without an account")
        app.enableStrictChecks()
        app.checkAccessibility()
        tap("Start without an account")
        val pages = listOf(
            "What matters, on top",
            "One swipe away",
            "Nothing gets lost",
            "Your day",
            "What your phone should allow"
        )
        for (page in pages) {
            app.waitForText(page)
            app.checkAccessibility()
            tap("Next")
        }
        app.waitForText("What's the one thing you need to do today?")
        // Without a task the button is off, and a button that is off may be faint.
        app.disableAccessibilityChecks()
        app.onNode(hasSetTextAction()).performTextInput("Call the bank")
        app.enableStrictChecks()
        app.checkAccessibility()
    }
}

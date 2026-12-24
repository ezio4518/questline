package io.github.ezio4518.questline

import android.content.pm.ActivityInfo
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test

/** The Today screen in the real app, from the finger to the rules and back. */
@OptIn(ExperimentalTestApi::class)
class TodayFlowTest {
    @get:Rule
    val app = createAndroidComposeRule<MainActivity>()

    private val field get() = app.onNode(hasSetTextAction())

    private val submitVisaForm get() = app.onNodeWithText("Submit visa form")

    private fun turnThePhone() {
        app.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        app.waitForIdle()
    }

    private fun type(text: String) {
        app.onNodeWithText("Add a quest…").performClick()
        field.performTextInput(text)
    }

    @Test
    fun aTickedTaskCounts() {
        app.onNodeWithText("1 of 4 main quests done").assertIsDisplayed()

        submitVisaForm.performSemanticsAction(SemanticsActions.OnClick)

        app.onNodeWithText("2 of 4 main quests done").assertIsDisplayed()
    }

    @Test
    fun aTapOnTheCircleTicks() {
        submitVisaForm.performTouchInput { click(centerLeft + Offset(24.dp.toPx(), 0f)) }

        app.onNodeWithText("2 of 4 main quests done").assertIsDisplayed()
    }

    @Test
    fun turningThePhoneKeepsTheChanges() {
        submitVisaForm.performSemanticsAction(SemanticsActions.OnClick)
        turnThePhone()

        app.onNodeWithText("2 of 4 main quests done").assertIsDisplayed()
    }

    @Test
    fun aRowIsOneCheckboxForTalkBack() {
        submitVisaForm.assertIsOff().assert(hasText("Overdue"))
            .assert(hasContentDescription("Pushed 2 times"))
    }

    @Test
    fun theAddButtonAdds() {
        type("call the bank !")
        app.onNodeWithText("Add").performClick()

        app.onNodeWithText("1 of 5 main quests done").assertIsDisplayed()
        field.assertDoesNotExist()
    }

    @Test
    fun theKeyOnTheScreenAdds() {
        type("call the bank !")
        field.performImeAction()

        app.onNodeWithText("1 of 5 main quests done").assertIsDisplayed()
    }

    @Test
    fun enterOnARealKeyboardAdds() {
        type("call the bank !")
        field.performKeyInput { pressKey(Key.Enter) }

        app.onNodeWithText("1 of 5 main quests done").assertIsDisplayed()
    }

    @Test
    fun typingGoesOnAfterThePhoneIsTurned() {
        type("call the")
        turnThePhone()
        field.performTextInput(" bank")

        app.onNodeWithText("call the bank").assertIsDisplayed()
    }
}

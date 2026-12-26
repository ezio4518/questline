package io.github.ezio4518.questline

import android.app.ActivityManager
import android.content.Intent
import android.os.ParcelFileDescriptor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.HandleSettings
import io.github.ezio4518.questline.core.model.PanelSettings
import io.github.ezio4518.questline.core.model.PanelSide
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext

private const val VISA = "Submit visa form"
private const val NOT_ALLOWED = "The edge panel needs your permission."
private const val OFFER = "Turn on the edge panel"
private const val WAIT_MS = 5_000L

/** The edge panel above the home screen, moved by touches of the system. */
class PanelFlowTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @After
    fun turnOff() {
        turn(isOn = false)
        allow(isAllowed = false)
    }

    @Test
    fun aTaskIsTickedAboveAnotherAppAndUndoTakesItBack() {
        allow(isAllowed = true)
        turn(isOn = true)
        waitFor { isRunning() }
        shell("input keyevent KEYCODE_HOME")
        pullOut()

        app.onNode(isToggleable() and hasText(VISA)).performTouchInput {
            // The circle. The rest of the row opens the task.
            click(centerLeft + Offset(24.dp.toPx(), 0f))
        }
        waitFor { app.onNodeWithText("Undo").isDisplayed() }
        app.onNodeWithText("Undo").performClick()
        waitFor { app.onNodeWithText(VISA).isDisplayed() }

        shell("input keyevent KEYCODE_BACK")
        waitFor { !app.onNodeWithText(VISA).isDisplayed() }
    }

    @Test
    fun aTaskIsAddedAndHalfTypedTextIsKept() {
        allow(isAllowed = true)
        turn(isOn = true)
        waitFor { isRunning() }
        shell("input keyevent KEYCODE_HOME")
        pullOut()

        app.onNodeWithText("Add a quest…").performClick()
        app.onNode(hasSetTextAction()).performTextInput("Call the bank !")
        app.onNodeWithContentDescription("Close the panel")
            .performTouchInput { click(centerLeft) }
        waitFor { !app.onNodeWithText("Add").isDisplayed() }
        pullOut()
        app.onNodeWithText("Add").performClick()
        waitFor { app.onNode(isToggleable() and hasText("Call the bank")).isDisplayed() }
    }

    @Test
    fun aTapOnATaskShowsItInTheApp() {
        allow(isAllowed = true)
        turn(isOn = true)
        waitFor { isRunning() }
        shell("input keyevent KEYCODE_HOME")
        pullOut()

        app.onNodeWithText(VISA).performClick()
        waitFor { app.onNodeWithText("Add notes").isDisplayed() }
        app.onNodeWithText("Add notes").assertIsDisplayed()
    }

    @Test
    fun aSweptDayLeadsToTomorrow() {
        for (title in listOf(VISA, "Plan the week", "Gym")) {
            data.changeTo(title) { copy(plannedDate = plannedDate?.plus(1, DateTimeUnit.DAY)) }
        }
        allow(isAllowed = true)
        turn(isOn = true)
        waitFor { isRunning() }
        shell("input keyevent KEYCODE_HOME")
        pullOut(until = "Tomorrow · 3")

        app.onNodeWithText("Tomorrow · 3").performClick()
        waitFor { app.onNodeWithText(VISA).isDisplayed() }
    }

    @Test
    fun theOfferOnTodayGoesAwayForGood() {
        app.waitForText(OFFER)
        app.onNodeWithText("Not now").performClick()
        waitFor { app.onAllNodesWithText(OFFER).fetchSemanticsNodes().isEmpty() }
        app.activityRule.scenario.recreate()
        app.waitForText(VISA)
        app.onNodeWithText(OFFER).assertDoesNotExist()
        assertFalse(isRunning())
    }

    @Test
    fun theOfferTurnsThePanelOn() {
        allow(isAllowed = true)
        app.waitForText(OFFER)
        app.onNodeWithText("Turn on").performClick()
        waitFor { isRunning() }
        waitFor { app.onAllNodesWithText(OFFER).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun aHandleOnTheLeftIsPulledToTheRight() {
        allow(isAllowed = true)
        turn(isOn = true, handle = HandleSettings(side = PanelSide.LEFT))
        waitFor { isRunning() }
        shell("input keyevent KEYCODE_HOME")
        pullOut(side = PanelSide.LEFT)
        app.onNodeWithText(VISA).assertIsDisplayed()
    }

    @Test
    fun theHandleHidesWhileTheUserTypes() {
        val setting = "secure show_ime_with_hard_keyboard"
        val before = shell("settings get $setting").trim()
        shell("settings put $setting 1")
        try {
            // The panel has the same line. Before it is on, there is only the one of the app.
            app.onNodeWithText("Add a quest…").performClick()
            allow(isAllowed = true)
            turn(isOn = true)
            waitFor { handleIsHidden() }
            // With the keyboard above the handle, it would cover the popups of the app as well.
            waitFor { !keyboardIsAboveTheHandle() }
            app.onNodeWithText("Cancel").performClick()
            waitFor { isRunning() && !handleIsHidden() }
            waitFor { keyboardIsAboveTheHandle() }
        } finally {
            shell("settings put $setting $before")
        }
    }

    @Test
    fun theHandleHidesInFullScreenAlsoWhenItStaysWithTheKeyboard() {
        allow(isAllowed = true)
        val settings = PanelSettings(isOn = true, hideWithKeyboard = false)
        runBlocking {
            GlobalContext.get().get<SettingsRepository>().update { it.copy(panel = settings) }
        }
        waitFor { isRunning() && !handleIsHidden() && !keyboardIsAboveTheHandle() }
        app.runOnUiThread {
            val window = app.activity.window
            WindowCompat.getInsetsController(window, window.decorView)
                .hide(WindowInsetsCompat.Type.statusBars())
        }
        waitFor { handleIsHidden() }
    }

    @Test
    fun theSwitchTurnsItOff() {
        allow(isAllowed = true)
        turn(isOn = true)
        waitFor { isRunning() }
        turn(isOn = false)
        waitFor { !isRunning() }
    }

    @Test
    fun nothingStartsWithoutThePermission() {
        allow(isAllowed = false)
        turn(isOn = true)
        app.waitForText(VISA)
        assertFalse(isRunning())
    }

    @Test
    fun aLostPermissionIsShownOnTodayAndLeadsToTheSettings() {
        allow(isAllowed = true)
        turn(isOn = true)
        waitFor { isRunning() }
        shell("input keyevent KEYCODE_HOME")
        pullOut()
        allow(isAllowed = false)
        waitFor { !isRunning() }

        context.startActivity(context.appIntent(null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        app.waitForText(NOT_ALLOWED)
        app.onNodeWithText(NOT_ALLOWED).performClick()
        waitFor { app.onNodeWithText("Day").isDisplayed() }
    }

    /** Only the handle is as wide as this, and only a hidden window is transparent. */
    private fun handleIsHidden(): Boolean {
        val width = (HandleSettings().touchWidth * context.resources.displayMetrics.density).toInt()
        return shell("dumpsys window windows").lines()
            .any { "(${width}x" in it && "alpha=0.0" in it }
    }

    /** The windows of the panel have the name of the app and not of an activity. */
    private fun keyboardIsAboveTheHandle() = shell("dumpsys window").lines()
        .any { "mImeLayeringTarget" in it && it.endsWith(" ${context.packageName}}") }

    private fun pullOut(side: PanelSide = PanelSide.RIGHT, until: String = VISA) {
        val screen = context.resources.displayMetrics
        val y = (screen.heightPixels * 0.4f).toInt()
        val start = if (side == PanelSide.LEFT) 5 else screen.widthPixels - 5
        // The home screen needs a moment before the touches go to the right window.
        Thread.sleep(1_000)
        shell("input swipe $start $y ${screen.widthPixels / 2} $y 250")
        waitFor { app.onNodeWithText(until).isDisplayed() }
    }

    private fun turn(isOn: Boolean, handle: HandleSettings = HandleSettings()) = runBlocking {
        GlobalContext.get().get<SettingsRepository>().update {
            it.copy(panel = PanelSettings(isOn, handle))
        }
    }

    private fun allow(isAllowed: Boolean) {
        val mode = if (isAllowed) "allow" else "deny"
        shell("appops set ${context.packageName} SYSTEM_ALERT_WINDOW $mode")
    }

    @Suppress("DEPRECATION") // It still tells an app about its own services.
    private fun isRunning() = context.getSystemService(ActivityManager::class.java)
        .getRunningServices(Int.MAX_VALUE)
        .any { it.service.className.endsWith("PanelService") }

    private fun waitFor(condition: () -> Boolean) = app.waitUntil(WAIT_MS, condition)

    /** Reading to the end waits until the command is done. */
    private fun shell(command: String): String {
        val output = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(output).use { it.readBytes() }
            .decodeToString()
    }
}

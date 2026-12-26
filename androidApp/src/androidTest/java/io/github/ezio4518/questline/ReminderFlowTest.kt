package io.github.ezio4518.questline

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.os.Build
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.notices.NoticeAction
import io.github.ezio4518.questline.core.notices.NoticeButton
import io.github.ezio4518.questline.core.notices.NoticeCard
import io.github.ezio4518.questline.core.notices.NoticeEngine
import io.github.ezio4518.questline.core.notices.Notifier
import io.github.ezio4518.questline.core.rules.Notice
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalTime
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext

private const val GYM = "Gym"
private const val WAIT_MS = 5_000L

/** Never in the future. The app takes the reminder of a later time away again. */
private val DAY_START = LocalTime(hour = 4, minute = 0)

/** The buttons of a real notification. That it comes on time is for the tests of the engine. */
class ReminderFlowTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val manager =
        instrumentation.targetContext.getSystemService(NotificationManager::class.java)

    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.grantRuntimePermission(
                instrumentation.targetContext.packageName,
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
    }

    @After
    fun clear() = manager.cancelAll()

    @Test
    fun doneFinishesTheTaskAndTakesTheReminderAway() {
        remindOf(GYM, NoticeAction.DONE)
        reminder().actions.single().actionIntent.send()
        waitFor { task(GYM).status is TaskStatus.Done && reminders().isEmpty() }
    }

    @Test
    fun aThirdPushOpensFinalBoss() {
        data.changeTo(GYM) { copy(tier = Tier.SIDE, pushCount = 2) }
        remindOf(GYM, NoticeAction.PUSH_IN_APP)
        reminder().actions.single().actionIntent.sendFromHere()
        waitFor { app.onNodeWithText("Do it today").isDisplayed() }
        app.onNodeWithText("Do it today").performClick()
        waitFor { task(GYM).let { it.tier == Tier.MAIN && !it.needsDecision } }
    }

    @Test
    fun aTapOpensTheTask() {
        remindOf(GYM, NoticeAction.DONE)
        reminder().contentIntent.sendFromHere()
        waitFor { app.onNodeWithText("Reminder").isDisplayed() }
    }

    @Test
    fun aNudgeOpensItsRitual() {
        show(Notice.LockIn(main = 3))
        reminder().contentIntent.sendFromHere()
        waitFor { app.onNodeWithText("Let's go").isDisplayed() }
    }

    private fun remindOf(title: String, action: NoticeAction) {
        data.changeTo(title) { copy(reminderTime = DAY_START) }
        // A tick from before the change would take the notification away again.
        runBlocking { GlobalContext.get().get<NoticeEngine>().tick() }
        show(Notice.Reminder(task(title)), NoticeButton(action, action.name))
    }

    private fun show(notice: Notice, vararg buttons: NoticeButton) {
        val card = NoticeCard(notice, "Test", notice.key, text = "", buttons.toList())
        GlobalContext.get().get<Notifier>().show(card, isSilent = false)
        waitFor { reminders().size == 1 }
    }

    /** Android opens a screen from here only for an app that is on the screen itself. */
    private fun PendingIntent.sendFromHere() = app.runOnUiThread { send() }

    private fun reminder() = reminders().single()

    private fun reminders(): List<Notification> =
        manager.activeNotifications.filter { it.tag != null }.map { it.notification }

    private fun task(title: String): Task = runBlocking {
        GlobalContext.get().get<Quests>().snapshots.first().state.tasks.single { it.title == title }
    }

    private fun waitFor(condition: () -> Boolean) = app.waitUntil(WAIT_MS, condition)
}

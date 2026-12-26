package io.github.ezio4518.questline

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.filters.SdkSuppress
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.CalendarSettings
import io.github.ezio4518.questline.core.model.PanelSettings
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext

/** The phone's real calendar store. Only from Android 10 on can a test write into it. */
@SdkSuppress(minSdkVersion = 29)
class CalendarFlowTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val phone = PhoneEvents()

    @get:Rule(order = 2)
    val app = createAndroidComposeRule<MainActivity>()

    /**
     * The offer of the calendar comes after the one of the panel. Other calendars on the phone can
     * have an earlier meeting, so only the one of the tests is chosen.
     */
    @Before
    fun connect() {
        val settings = GlobalContext.get().get<SettingsRepository>()
        val answered = PanelSettings(isOffered = false)
        val onlyOurs = CalendarSettings(chosen = setOf(TEST_CALENDAR))
        runBlocking { settings.update { it.copy(panel = answered, calendar = onlyOurs) } }
        app.waitForText("Connect")
        app.onNodeWithText("Connect").performClick()
    }

    @Test
    fun theNextMeetingIsOnTodayAndFollowsTheCalendar() {
        val event = phone.add("Design review", inMinutes = 30)
        app.waitForText("Design review")

        phone.rename(event, "Design review with Asha")
        app.waitForText("Design review with Asha")
    }

    @Test
    fun aMeetingOfAnotherDayGetsAPrepTask() {
        phone.add("Design review", inMinutes = 2 * DAY_MINUTES)
        app.onNodeWithText("Upcoming").performClick()
        app.waitForText("Design review")

        app.onNodeWithContentDescription("More for Design review").performClick()
        app.onNodeWithText("Add prep task").performClick()
        app.waitForText("Prep: Design review")
    }

    @Test
    fun anEventThatSoundsLikeATaskBecomesOneAndAsksOnlyOnce() {
        phone.add("Pay rent", inMinutes = 2 * DAY_MINUTES)
        app.onNodeWithText("Upcoming").performClick()
        app.waitForText("Turn into task?")

        app.onNodeWithText("Turn into task?").performClick()
        app.waitUntil(WAIT_MS) {
            app.count("Pay rent") == 2 && app.count("Turn into task?") == 0
        }
    }

    @Test
    fun turningTheCalendarOffTakesTheMeetingAway() {
        phone.add("Design review", inMinutes = 30)
        app.waitForText("Design review")

        app.onNodeWithText("Settings").performClick()
        app.onNodeWithText("Test calendar").performScrollTo()
        app.onNodeWithText("Show my calendar").performClick()
        app.onNodeWithText("Today").performClick()

        app.waitUntil(WAIT_MS) {
            app.count("Design review") == 0
        }
        app.waitForText("Submit visa form")
    }

    private fun ComposeTestRule.count(text: String) =
        onAllNodes(hasText(text)).fetchSemanticsNodes().size

    private companion object {
        const val WAIT_MS = 5_000L
        const val DAY_MINUTES = 24 * 60
    }
}

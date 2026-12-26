package io.github.ezio4518.questline.feature.rituals

import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventItem
import io.github.ezio4518.questline.core.model.EventResponse
import io.github.ezio4518.questline.core.model.EventTime
import io.github.ezio4518.questline.core.model.EventType
import io.github.ezio4518.questline.core.words.ClassicWords
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.feature.components.MeetingActions
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.Rule
import org.junit.Test

class RitualScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = PHONE)

    private val day = sampleDay()

    private fun shoot(
        words: Words = GenZWords,
        dark: Boolean = true,
        screen: @Composable () -> Unit
    ) = paparazzi.snapshot { QuestlineTheme(dark = dark, words = words, content = screen) }

    @Composable
    private fun LockIn(calendar: CalendarSnapshot = CalendarSnapshot.Off) = LockInScreen(
        state = lockInState(day, kept = emptySet(), calendar),
        onAction = {},
        onKeep = {},
        onFinish = {},
        onClose = {},
        meetingActions = MeetingActions(),
        onCalendarFix = {}
    )

    private fun event(title: String, startsIn: Duration, optional: Boolean = false) = EventItem(
        id = EventId(title),
        calendarId = CalendarId("me"),
        title = title,
        time = EventTime.Timed(day.now.instant + startsIn, day.now.instant + startsIn + 1.hours),
        type = EventType.DEFAULT,
        response = EventResponse.ACCEPTED,
        optional = optional
    )

    @Test
    fun lockInWithMeetings() = shoot {
        val events = listOf(event("Standup", 1.hours), event("All hands", 3.hours, optional = true))
        LockIn(CalendarSnapshot.Connected(events))
    }

    @Test
    fun lockInWithoutMeetings() = shoot { LockIn(CalendarSnapshot.Connected(emptyList())) }

    @Test
    fun lockInWithABrokenCalendar() = shoot {
        LockIn(CalendarSnapshot.Broken(CalendarProblem.NOT_ALLOWED))
    }

    @Composable
    private fun WrapUp(state: WrapUpState = wrapUpState(day)) =
        WrapUpScreen(state, onAction = {}, onFinish = {}, onClose = {})

    @Test
    fun lockIn() = shoot { LockIn() }

    @Test
    fun lockInLightClassic() = shoot(ClassicWords, dark = false) { LockIn() }

    @Test
    fun lockInLargestFont() {
        paparazzi.unsafeUpdateConfig(LARGEST_FONT)
        shoot { LockIn() }
    }

    @Test
    fun wrapUp() = shoot { WrapUp() }

    @Test
    fun wrapUpLightClassic() = shoot(ClassicWords, dark = false) { WrapUp() }

    @Test
    fun wrapUpWithNothingLeft() = shoot {
        WrapUp(wrapUpState(day).copy(open = emptyList(), tomorrow = emptyList()))
    }

    @Composable
    private fun CatchUp() {
        val ids = day.state.tasks.map { it.id }
        val before = day.now.today.minus(3, DateTimeUnit.DAY)
        val later = before.plus(1, DateTimeUnit.DAY)
        CatchUpScreen(
            state = catchUpState(day, mapOf(before to ids.take(2), later to ids.subList(2, 5))),
            onAction = {},
            onMoveAll = {},
            onVaultAll = {},
            onClose = {}
        )
    }

    @Test
    fun catchUp() = shoot { CatchUp() }

    @Test
    fun catchUpLightClassic() = shoot(ClassicWords, dark = false) { CatchUp() }

    @Test
    fun catchUpLargestFont() {
        paparazzi.unsafeUpdateConfig(LARGEST_FONT)
        shoot { CatchUp() }
    }

    private companion object {
        val PHONE = DeviceConfig.PIXEL_6A
        val LARGEST_FONT = PHONE.copy(screenHeight = 4600, fontScale = 2f)
    }
}

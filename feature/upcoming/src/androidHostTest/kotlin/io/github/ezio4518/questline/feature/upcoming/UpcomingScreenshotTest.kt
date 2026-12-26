package io.github.ezio4518.questline.feature.upcoming

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.EventId
import io.github.ezio4518.questline.core.model.EventLink
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.words.ClassicWords
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.feature.components.MeetingActions
import io.github.ezio4518.questline.feature.components.MeetingState
import io.github.ezio4518.questline.feature.components.Place
import io.github.ezio4518.questline.feature.components.Section
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test

/** Draws the whole screen on a 6.1 inch phone and compares it with the saved picture. */
class UpcomingScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = PHONE)

    private val upcoming = UpcomingState(
        today = LocalDate(2026, 12, 24),
        days = listOf(
            Section(
                LocalDate(2026, 12, 25),
                listOf(
                    row("a", "Renew bike insurance", Tier.MAIN),
                    row("b", "Gym", Tier.SIDE).copy(pushCount = 1, estimateMin = 60)
                )
            ),
            Section(LocalDate(2026, 12, 26), emptyList()),
            Section(LocalDate(2026, 12, 27), listOf(row("c", "Order protein", Tier.BONUS)))
        ),
        meetings = mapOf(
            LocalDate(2026, 12, 25) to listOf(
                meeting("Christmas", "All day"),
                meeting("Pay rent", "11:00 – 11:30 am").copy(asksForTask = true),
                meeting("Design review", "2:00 – 2:45 pm"),
                meeting("All hands", "5:00 – 6:00 pm · Optional", isOptional = true)
            )
        )
    )

    private fun meeting(title: String, detail: String, isOptional: Boolean = false): MeetingState {
        val start = Instant.parse("2026-12-25T08:30:00Z")
        val link = EventLink(EventId(title), start, start)
        return MeetingState(link, LocalDate(2026, 12, 25), title, detail, isOptional)
    }

    private fun row(id: String, title: String, tier: Tier) =
        TaskRowState(TaskId(id), title, tier, place = Place.UPCOMING)

    private fun shoot(
        words: Words = GenZWords,
        dark: Boolean = true,
        upcoming: UpcomingState = this.upcoming
    ) = paparazzi.snapshot {
        QuestlineTheme(dark = dark, words = words) {
            UpcomingScreen(upcoming, {}, MeetingActions(), {})
        }
    }

    @Test
    fun genZ() = shoot()

    @Test
    fun lightClassic() = shoot(words = ClassicWords, dark = false)

    @Test
    fun brokenCalendar() {
        val problem = CalendarProblem.NOT_ALLOWED
        shoot(upcoming = upcoming.copy(meetings = emptyMap(), calendarProblem = problem))
    }

    @Test
    fun largestFont() {
        paparazzi.unsafeUpdateConfig(PHONE.copy(screenHeight = 3400, fontScale = 2f))
        shoot()
    }

    private companion object {
        val PHONE = DeviceConfig.PIXEL_6A
    }
}

package io.github.ezio4518.questline.feature.settings

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.data.CalendarState
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarInfo
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.CalendarSettings
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.NoticeHealth
import io.github.ezio4518.questline.core.model.PanelHealth
import io.github.ezio4518.questline.core.model.PanelSettings
import io.github.ezio4518.questline.core.model.PhoneBrand
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.model.WordingMode
import io.github.ezio4518.questline.core.words.words
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import org.junit.Rule
import org.junit.Test

class SettingsScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = TALL)

    private fun shoot(
        settings: AppSettings = AppSettings(),
        notSaved: Boolean = false,
        health: PanelHealth = PanelHealth(isAllowed = false),
        notices: NoticeHealth = NoticeHealth(),
        calendar: CalendarState = CalendarState(CalendarSnapshot.Off)
    ) = paparazzi.snapshot {
        QuestlineTheme(
            dark = settings.theme != ThemeMode.LIGHT,
            words = settings.wording.words
        ) {
            val about = AboutApp("1.0", hasWallpaperColors = true)
            val state = SettingsState(settings, about, notSaved, health, notices, calendar)
            SettingsScreen(
                state = state,
                onChange = {},
                onPanelAsk = {},
                onBatteryOpen = {},
                onNoticesOpen = {},
                onAlarmsOpen = {},
                onCalendarConnect = {},
                onCalendarFix = {}
            )
        }
    }

    @Test
    fun defaults() = shoot()

    @Test
    fun lightClassic() = shoot(
        AppSettings(
            theme = ThemeMode.LIGHT,
            wording = WordingMode.CLASSIC,
            panel = PanelSettings(isOn = true)
        ),
        notSaved = true,
        notices = NoticeHealth(isAllowed = false, isExact = false)
    )

    @Test
    fun withTheHandle() {
        paparazzi.unsafeUpdateConfig(TALL.copy(screenHeight = 6000))
        shoot(
            AppSettings(panel = PanelSettings(isOn = true)),
            health = PanelHealth(isSpared = false, wasStopped = true, brand = PhoneBrand.XIAOMI)
        )
    }

    @Test
    fun withCalendars() {
        val own = CalendarInfo(CalendarId("a"), "me@example.com", "me@example.com", isMain = true)
        val family = CalendarInfo(CalendarId("b"), "Family", "me@example.com", isMain = false)
        val events = CalendarSnapshot.Connected(emptyList())
        shoot(
            AppSettings(calendar = CalendarSettings(isOn = true)),
            calendar = CalendarState(events, listOf(own, family), setOf(own.id))
        )
    }

    @Test
    fun withoutACalendar() = shoot(
        AppSettings(calendar = CalendarSettings(isOn = true)),
        calendar = CalendarState(CalendarSnapshot.Broken(CalendarProblem.NO_CALENDAR))
    )

    @Test
    fun largestFont() {
        paparazzi.unsafeUpdateConfig(TALL.copy(screenHeight = 6400, fontScale = 2f))
        shoot()
    }

    private companion object {
        /** High enough for the whole list. */
        val TALL = DeviceConfig.PIXEL_6A.copy(screenHeight = 4200)
    }
}

package io.github.ezio4518.questline.feature.settings

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.model.AppSettings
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
        notices: NoticeHealth = NoticeHealth()
    ) = paparazzi.snapshot {
        QuestlineTheme(
            dark = settings.theme != ThemeMode.LIGHT,
            words = settings.wording.words
        ) {
            val about = AboutApp("1.0", hasWallpaperColors = true)
            val state = SettingsState(settings, about, notSaved, health, notices)
            SettingsScreen(
                state = state,
                onChange = {},
                onPanelAsk = {},
                onBatteryOpen = {},
                onNoticesOpen = {},
                onAlarmsOpen = {}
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
        paparazzi.unsafeUpdateConfig(TALL.copy(screenHeight = 5500))
        shoot(
            AppSettings(panel = PanelSettings(isOn = true)),
            health = PanelHealth(isSpared = false, wasStopped = true, brand = PhoneBrand.XIAOMI)
        )
    }

    @Test
    fun largestFont() {
        paparazzi.unsafeUpdateConfig(TALL.copy(screenHeight = 5700, fontScale = 2f))
        shoot()
    }

    private companion object {
        /** High enough for the whole list. */
        val TALL = DeviceConfig.PIXEL_6A.copy(screenHeight = 3700)
    }
}

package io.github.ezio4518.questline.feature.settings

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.model.AppSettings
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
        health: PanelHealth = PanelHealth(isAllowed = false)
    ) = paparazzi.snapshot {
        QuestlineTheme(
            dark = settings.theme != ThemeMode.LIGHT,
            words = settings.wording.words
        ) {
            val about = AboutApp("1.0", hasWallpaperColors = true)
            val state = SettingsState(settings, about, notSaved, health)
            SettingsScreen(state, onChange = {}, onPanelAsk = {}, onBatteryOpen = {})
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
        notSaved = true
    )

    @Test
    fun withTheHandle() {
        paparazzi.unsafeUpdateConfig(TALL.copy(screenHeight = 5000))
        shoot(
            AppSettings(panel = PanelSettings(isOn = true)),
            health = PanelHealth(isSpared = false, wasStopped = true, brand = PhoneBrand.XIAOMI)
        )
    }

    @Test
    fun largestFont() {
        paparazzi.unsafeUpdateConfig(TALL.copy(screenHeight = 4900, fontScale = 2f))
        shoot()
    }

    private companion object {
        /** High enough for the whole list. */
        val TALL = DeviceConfig.PIXEL_6A.copy(screenHeight = 3100)
    }
}

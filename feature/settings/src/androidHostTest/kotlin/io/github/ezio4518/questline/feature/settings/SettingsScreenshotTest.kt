package io.github.ezio4518.questline.feature.settings

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.model.WordingMode
import io.github.ezio4518.questline.core.words.words
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import org.junit.Rule
import org.junit.Test

class SettingsScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = TALL)

    private fun shoot(settings: AppSettings = AppSettings(), notSaved: Boolean = false) =
        paparazzi.snapshot {
            QuestlineTheme(
                dark = settings.theme != ThemeMode.LIGHT,
                words = settings.wording.words
            ) {
                val about = AboutApp("1.0", hasWallpaperColors = true)
                SettingsScreen(SettingsState(settings, about, notSaved), onChange = {})
            }
        }

    @Test
    fun defaults() = shoot()

    @Test
    fun lightClassic() =
        shoot(AppSettings(theme = ThemeMode.LIGHT, wording = WordingMode.CLASSIC), notSaved = true)

    @Test
    fun largestFont() {
        paparazzi.unsafeUpdateConfig(TALL.copy(screenHeight = 4200, fontScale = 2f))
        shoot()
    }

    private companion object {
        /** High enough for the whole list. */
        val TALL = DeviceConfig.PIXEL_6A.copy(screenHeight = 2700)
    }
}

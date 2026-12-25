package io.github.ezio4518.questline.feature.upcoming

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.words.ClassicWords
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.feature.components.Place
import io.github.ezio4518.questline.feature.components.Section
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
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
        )
    )

    private fun row(id: String, title: String, tier: Tier) =
        TaskRowState(TaskId(id), title, tier, place = Place.UPCOMING)

    private fun shoot(words: Words = GenZWords, dark: Boolean = true) = paparazzi.snapshot {
        QuestlineTheme(dark = dark, words = words) { UpcomingScreen(upcoming, onAction = {}) }
    }

    @Test
    fun genZ() = shoot()

    @Test
    fun lightClassic() = shoot(words = ClassicWords, dark = false)

    @Test
    fun largestFont() {
        paparazzi.unsafeUpdateConfig(PHONE.copy(screenHeight = 2800, fontScale = 2f))
        shoot()
    }

    private companion object {
        val PHONE = DeviceConfig.PIXEL_6A
    }
}

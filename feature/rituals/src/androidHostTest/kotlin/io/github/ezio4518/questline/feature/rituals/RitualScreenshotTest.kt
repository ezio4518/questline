package io.github.ezio4518.questline.feature.rituals

import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.words.ClassicWords
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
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
    private fun LockIn() = LockInScreen(
        state = lockInState(day, kept = emptySet()),
        onAction = {},
        onKeep = {},
        onFinish = {},
        onClose = {}
    )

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

    private companion object {
        val PHONE = DeviceConfig.PIXEL_6A
        val LARGEST_FONT = PHONE.copy(screenHeight = 4600, fontScale = 2f)
    }
}

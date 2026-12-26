package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.words.ClassicWords
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test

/** The celebrations, stopped in the middle. */
class CheersScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6A)

    private fun shoot(
        words: Words = GenZWords,
        dark: Boolean = true,
        content: @Composable () -> Unit
    ) = paparazzi.snapshot {
        QuestlineTheme(dark = dark, words = words) {
            Surface(color = MaterialTheme.colorScheme.background) {
                Box(Modifier.fillMaxSize()) { content() }
            }
        }
    }

    @Test
    fun confetti() = shoot {
        for ((index, outcome) in Outcome.entries.withIndex()) {
            val burst = Burst(Offset(120f, 400f + 700f * index), outcome, Random(index))
            ConfettiFrame(burst, place = Offset.Zero, progress = { 0.4f })
        }
    }

    @Test
    fun sweep() = shoot { SweepFrame(progress = { 0.5f }, random = Random(1)) }

    @Test
    fun sweepClassicAndLight() = shoot(words = ClassicWords, dark = false) {
        SweepFrame(progress = { 0.5f }, random = Random(1))
    }
}

package io.github.ezio4518.questline.feature.prompts

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.words.ClassicWords
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.core.words.wasPushed
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test

/** The questions, without the sheet around them, and the message bar. */
class PromptsScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6A,
        renderingMode = SessionParams.RenderingMode.SHRINK
    )

    private fun shoot(words: Words = GenZWords, dark: Boolean = true) = paparazzi.snapshot {
        QuestlineTheme(dark = dark, words = words) {
            Surface {
                Column {
                    FinalBossContent(FINAL_BOSS, onChoice = {})
                    ConfirmPushContent("Finish Q4 planning doc", onPush = {}, onKeep = {})
                    MessageBar(PUSHED, onUndo = {}, onTimeUp = {})
                    MessageBar(FINISHED, onUndo = {}, onTimeUp = {})
                }
            }
        }
    }

    @Test
    fun genZ() = shoot()

    @Test
    fun classic() = shoot(words = ClassicWords)

    @Test
    fun light() = shoot(dark = false)

    @Test
    fun largestFont() {
        paparazzi.unsafeUpdateConfig(
            DeviceConfig.PIXEL_6A.copy(screenHeight = 3600, fontScale = 2f)
        )
        shoot()
    }

    private companion object {
        val FINAL_BOSS = Prompt.FinalBoss(
            id = TaskId("visa"),
            title = "Submit visa form",
            pushCount = 3,
            since = LocalDate(2026, 12, 21),
            today = LocalDate(2026, 12, 24)
        )
        val FINISHED =
            Message(undo = null, finished = "Submit visa form") { it.win(Outcome.ON_TIME, 1) }
        val PUSHED = Message(undo = null) { it.wasPushed(count = 2, isPromoted = true) }
    }
}

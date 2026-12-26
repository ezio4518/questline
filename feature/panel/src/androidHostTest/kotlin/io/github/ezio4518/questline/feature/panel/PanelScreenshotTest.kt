package io.github.ezio4518.questline.feature.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.PanelSide
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.words.ClassicWords
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.feature.components.QuickAddInput
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.prompts.Prompt
import io.github.ezio4518.questline.feature.today.TodayState
import io.github.ezio4518.questline.feature.today.sampleToday
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test

/** The panel above another app, which is the grey area. */
class PanelScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = PHONE)

    private fun shoot(
        today: TodayState = sampleToday(),
        prompt: Prompt? = null,
        draft: QuickAddInput? = null,
        words: Words = GenZWords,
        dark: Boolean = true,
        openness: Float = 1f,
        side: PanelSide = PanelSide.RIGHT
    ) = paparazzi.snapshot {
        QuestlineTheme(dark = dark, words = words) {
            Box(Modifier.fillMaxSize().background(Color.LightGray)) {
                PanelScreen(
                    openness = { openness },
                    side = side,
                    today = today,
                    prompt = prompt,
                    draft = draft,
                    onAnswer = {},
                    onDraftChange = {},
                    onAdd = {},
                    onAction = {},
                    onAppOpen = {},
                    onEventOpen = {},
                    onClose = {}
                )
            }
        }
    }

    @Test
    fun genZ() = shoot()

    @Test
    fun classicAndLight() = shoot(words = ClassicWords, dark = false)

    @Test
    fun halfOpen() = shoot(openness = 0.5f)

    @Test
    fun brokenCalendar() {
        val problem = CalendarProblem.NOT_ALLOWED
        shoot(sampleToday().copy(upNext = null, calendarProblem = problem))
    }

    @Test
    fun leftSide() = shoot(side = PanelSide.LEFT)

    @Test
    fun emptyDay() {
        val today = sampleToday()
        val nothing = today.tiers.map { it.copy(tasks = emptyList()) }
        shoot(today.copy(tiers = nothing, done = emptyList(), mainDone = 0, mainTotal = 0))
    }

    /** The line for tomorrow is closed until somebody taps it. */
    @Test
    fun allDone() {
        val today = sampleToday()
        val rest = today.tiers.map { it.copy(tasks = emptyList()) }
        shoot(
            today.copy(
                tiers = rest,
                mainDone = today.mainTotal,
                tomorrow = today.tiers.first().tasks
            )
        )
    }

    @Test
    fun finalBoss() = shoot(
        prompt = Prompt.FinalBoss(TASK, "Submit visa form", pushCount = 3, since = null, TODAY)
    )

    @Test
    fun quickAdd() = shoot(draft = QuickAddInput("pay rent tmrw 9am !"))

    @Test
    fun aDateOnASmallPhone() {
        paparazzi.unsafeUpdateConfig(SMALL_PHONE)
        shoot(prompt = Prompt.PickDate(TASK, planned = LONG_AGO, today = LONG_AGO))
    }

    @Test
    fun sideways() {
        paparazzi.unsafeUpdateConfig(PHONE.copy(orientation = ScreenOrientation.LANDSCAPE))
        shoot()
    }

    @Test
    fun aDateSideways() {
        paparazzi.unsafeUpdateConfig(PHONE.copy(orientation = ScreenOrientation.LANDSCAPE))
        shoot(prompt = Prompt.PickDate(TASK, planned = LONG_AGO, today = LONG_AGO))
    }

    @Test
    fun largestFont() {
        paparazzi.unsafeUpdateConfig(PHONE.copy(fontScale = 2f))
        shoot()
    }

    private companion object {
        val TASK = TaskId("visa")
        val TODAY = LocalDate(2026, 12, 24)

        /** The calendar of Material circles the real day, so its month must not be on a picture. */
        val LONG_AGO = LocalDate(2025, 5, 15)
        val PHONE = DeviceConfig.PIXEL_6A

        /** 360 by 640 dp. */
        val SMALL_PHONE = PHONE.copy(
            screenWidth = 720,
            screenHeight = 1280,
            density = Density.XHIGH
        )
    }
}

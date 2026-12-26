package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.words.ClassicWords
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.PanelTexts
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test

/** Every state of a row and of the quick-add form, compared with the saved pictures. */
class ComponentsScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6A,
        renderingMode = SessionParams.RenderingMode.SHRINK
    )

    private fun shoot(
        words: Words = GenZWords,
        dark: Boolean = true,
        content: @Composable () -> Unit
    ) = paparazzi.snapshot {
        QuestlineTheme(dark = dark, words = words) {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.l),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s)
                ) {
                    content()
                }
            }
        }
    }

    private fun row(title: String, tier: Tier = Tier.SIDE) =
        TaskRowState(TaskId(title), title, tier)

    private val rows = listOf(
        row("Main", Tier.MAIN),
        row("Main with everything", Tier.MAIN).copy(
            pushCount = 2,
            overdue = true,
            reminderTime = LocalTime(9, 0),
            estimateMin = 90
        ),
        row("Side"),
        row("Pushed once").copy(pushCount = 1),
        row("Pushed for the third time", Tier.MAIN).copy(pushCount = 3, overdue = true),
        row("Bonus", Tier.BONUS),
        row("A title so long that even two lines are not enough for all of it, so it ends early"),
        row("Done early").copy(outcome = Outcome.EARLY),
        row("Done on time", Tier.MAIN).copy(outcome = Outcome.ON_TIME),
        row("Done late").copy(outcome = Outcome.LATE, pushCount = 2)
    )

    @Composable
    private fun Rows() {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            for (row in rows) TaskRow(row, onAction = {})
        }
    }

    @Test
    fun rowsGenZ() = shoot { Rows() }

    @Test
    fun rowsClassic() = shoot(words = ClassicWords) { Rows() }

    @Test
    fun rowsLight() = shoot(dark = false) { Rows() }

    @Test
    fun rowsLargestFont() {
        // The page is long, because the last rows would be cut off at the phone's own height.
        val page = DeviceConfig.PIXEL_6A.copy(screenHeight = 3200, fontScale = 2f)
        paparazzi.unsafeUpdateConfig(page)
        shoot { Rows() }
    }

    @Composable
    private fun Offer() = OfferCard(
        title = PanelTexts.OFFER,
        detail = PanelTexts.OFFER_DETAIL,
        accept = PanelTexts.TURN_ON,
        decline = PanelTexts.NOT_NOW,
        onAnswer = {}
    )

    @Test
    fun offer() = shoot { Offer() }

    @Test
    fun offerLight() = shoot(dark = false) { Offer() }

    @Composable
    private fun Form(text: String, notes: String? = null) {
        QuickAddForm(
            input = QuickAddInput(text),
            today = LocalDate(2026, 12, 24),
            notes = notes,
            onInputChange = {},
            onAdd = {},
            onCancel = {}
        )
    }

    @Test
    fun quickAddEmpty() = shoot { Form("") }

    @Test
    fun quickAddUnderstood() = shoot { Form("pay rent tmrw 9am 30m !") }

    @Test
    fun quickAddClassic() = shoot(words = ClassicWords) { Form("water plants every mon ?") }

    @Test
    fun quickAddShared() = shoot { Form("Best pasta", notes = "https://example.com/pasta") }

    @Test
    fun quickAddTooLong() = shoot { Form("a very long title ".repeat(9)) }
}

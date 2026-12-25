package io.github.ezio4518.questline.feature.details

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.model.ChecklistItem
import io.github.ezio4518.questline.core.model.ChecklistItemId
import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.PushEventId
import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.words.ClassicWords
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.feature.components.Place
import io.github.ezio4518.questline.feature.components.TaskRowState
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test

/** Draws the whole screen on a phone long enough for all of it. */
class DetailsScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = LONG_PHONE)

    private val today = LocalDate(2026, 12, 24)
    private val id = TaskId("a")

    private val full = DetailsState.Shown(
        today = today,
        task = TaskRowState(
            id,
            "Submit visa form",
            Tier.MAIN,
            pushCount = 2,
            overdue = true,
            reminderTime = LocalTime(9, 0),
            estimateMin = 30
        ),
        details = TaskDetails(
            title = "Submit visa form",
            notes = "The photo and the passport number are in the folder of the trip.",
            dueDate = LocalDate(2026, 12, 31),
            reminderTime = LocalTime(9, 0),
            estimateMin = 30
        ),
        plannedDate = today,
        steps = listOf(step("Print it", done = true), step("Sign it"), step("Book the slot")),
        pushes = listOf(push(from = 23, auto = true), push(from = 22, auto = false))
    )

    private fun step(title: String, done: Boolean = false) =
        ChecklistItem(ChecklistItemId(title), id, title, Rank("i"), done)

    private fun push(from: Int, auto: Boolean) = PushEvent(
        id = PushEventId("$from"),
        taskId = id,
        at = Instant.fromEpochSeconds(0),
        fromDate = LocalDate(2026, 12, from),
        toDate = LocalDate(2026, 12, from + 1),
        auto = auto
    )

    private fun shoot(
        state: DetailsState.Shown = full,
        words: Words = GenZWords,
        dark: Boolean = true
    ) = paparazzi.snapshot {
        QuestlineTheme(dark = dark, words = words) {
            DetailsScreen(
                state = state,
                onAction = {},
                onEdit = {},
                steps = StepActions({}, { _, _ -> }, {}),
                onBack = {}
            )
        }
    }

    @Test
    fun genZ() = shoot()

    @Test
    fun lightClassic() = shoot(words = ClassicWords, dark = false)

    @Test
    fun largestFont() {
        paparazzi.unsafeUpdateConfig(LONG_PHONE.copy(screenHeight = 5600, fontScale = 2f))
        shoot()
    }

    @Test
    fun plainTaskInTheVault() = shoot(
        DetailsState.Shown(
            today = today,
            task = TaskRowState(id, "Learn Kannada", Tier.SIDE, place = Place.VAULT),
            details = TaskDetails("Learn Kannada"),
            plannedDate = null
        )
    )

    @Test
    fun done() =
        shoot(full.copy(task = full.task.copy(outcome = Outcome.EARLY, place = Place.DONE)))

    private companion object {
        val LONG_PHONE = DeviceConfig.PIXEL_6A.copy(screenHeight = 3400)
    }
}

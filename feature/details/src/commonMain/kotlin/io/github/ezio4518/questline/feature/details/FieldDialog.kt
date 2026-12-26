package io.github.ezio4518.questline.feature.details

import androidx.compose.runtime.Composable
import io.github.ezio4518.questline.core.model.RepeatRule
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.words.DetailsTexts
import io.github.ezio4518.questline.core.words.minutesText
import io.github.ezio4518.questline.core.words.text
import io.github.ezio4518.questline.feature.components.ChoiceDialog
import io.github.ezio4518.questline.feature.components.DateDialog
import io.github.ezio4518.questline.feature.components.TextDialog
import io.github.ezio4518.questline.feature.components.TimeDialog
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Changes one field. Nothing is saved before the user says so. */
@Composable
internal fun FieldDialog(
    field: Field,
    details: TaskDetails,
    today: LocalDate,
    onEdit: ((TaskDetails) -> TaskDetails) -> Unit,
    onDismiss: () -> Unit
) {
    val tooLong = QuestlineTheme.words.titleTooLong
    when (field) {
        Field.TITLE -> TextDialog(
            title = DetailsTexts.TITLE,
            text = details.title,
            onSave = { title -> onEdit { it.copy(title = title) } },
            onDismiss = onDismiss,
            isOneLine = true,
            canSave = String::isNotBlank,
            problem = { typed -> tooLong.takeIf { typed.trim().length > Task.MAX_TITLE_LENGTH } }
        )

        Field.NOTES -> TextDialog(
            title = DetailsTexts.NOTES,
            text = details.notes.orEmpty(),
            onSave = { notes -> onEdit { it.copy(notes = notes.ifEmpty { null }) } },
            onDismiss = onDismiss,
            problem = { typed ->
                DetailsTexts.NOTES_TOO_LONG.takeIf { typed.length > Task.MAX_NOTES_LENGTH }
            }
        )

        Field.DUE -> DateDialog(
            selected = details.dueDate ?: today,
            first = today,
            onPick = { date -> onEdit { it.copy(dueDate = date) } },
            onDismiss = onDismiss,
            onRemove = details.dueDate?.let { { onEdit { it.copy(dueDate = null) } } }
        )

        Field.REMINDER -> TimeDialog(
            title = DetailsTexts.REMINDER,
            time = details.reminderTime ?: MORNING,
            onPick = { time -> onEdit { it.copy(reminderTime = time) } },
            onDismiss = onDismiss,
            onRemove = details.reminderTime?.let { { onEdit { it.copy(reminderTime = null) } } }
        )

        Field.ESTIMATE -> ChoiceDialog(
            title = DetailsTexts.ESTIMATE,
            choices = estimatesWith(details.estimateMin),
            chosen = details.estimateMin,
            onChoose = { minutes -> onEdit { it.copy(estimateMin = minutes) } },
            onDismiss = onDismiss,
            label = { it?.let(::minutesText) ?: DetailsTexts.NONE }
        )

        Field.REPEAT -> ChoiceDialog(
            title = DetailsTexts.REPEAT,
            choices = REPEATS,
            chosen = details.repeatRule,
            onChoose = { rule -> onEdit { it.copy(repeatRule = rule) } },
            onDismiss = onDismiss,
            label = { it?.text() ?: DetailsTexts.NONE }
        )
    }
}

private val MORNING = LocalTime(9, 0)

private val ESTIMATES = listOf(5, 10, 15, 30, 45, 60, 90, 120, 180, 240, Task.MAX_ESTIMATE_MIN)

/** Quick-add takes any number of minutes, so [current] can be one that is not on the list. */
internal fun estimatesWith(current: Int?): List<Int?> =
    listOf(null) + (ESTIMATES + listOfNotNull(current)).distinct().sorted()

private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

/** The same repeats that quick-add understands. */
private val REPEATS: List<RepeatRule?> = listOf(
    null,
    RepeatRule(DayOfWeek.entries.toSet()),
    RepeatRule(DayOfWeek.entries.toSet() - WEEKEND)
) + DayOfWeek.entries.map { RepeatRule(setOf(it)) }

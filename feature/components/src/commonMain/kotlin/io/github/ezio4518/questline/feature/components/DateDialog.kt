package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

private val CALENDAR_WIDTH = 360.dp

/**
 * A calendar to pick a day from.
 *
 * @param selected the day to start from.
 * @param first no day before it can be picked.
 * @param onRemove for a day that can also be none.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(
    selected: LocalDate,
    first: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null
) {
    val picker = rememberPicker(selected, first)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            PickButton(picker, first, onPick)
        },
        modifier = modifier,
        dismissButton = { DismissButtons(onDismiss, onRemove) }
    ) {
        // On a phone held sideways, the last weeks would be below the buttons.
        DatePicker(picker, Modifier.verticalScroll(rememberScrollState()))
    }
}

/** [DateDialog] for a place that can't open a dialog, such as the edge panel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateForm(
    selected: LocalDate,
    first: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val picker = rememberPicker(selected, first)
    Column(modifier) {
        ShrunkToFit(CALENDAR_WIDTH, Modifier.weight(1f, fill = false)) {
            DatePicker(
                state = picker,
                modifier = Modifier.verticalScroll(rememberScrollState()),
                title = null,
                headline = null,
                showModeToggle = false
            )
        }
        Row(Modifier.align(Alignment.End).padding(Spacing.s)) {
            DismissButtons(onDismiss, onRemove = null)
            PickButton(picker, first, onPick)
        }
    }
}

/** Draws [content] smaller where there is less room than the [width] that it insists on. */
@Composable
private fun ShrunkToFit(width: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val scale = (maxWidth / width).coerceAtMost(1f)
        CompositionLocalProvider(
            LocalDensity provides Density(density.density * scale, density.fontScale),
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberPicker(selected: LocalDate, first: LocalDate) = rememberDatePickerState(
    initialSelectedDateMillis = selected.toPickerMillis(),
    selectableDates = From(first)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickButton(picker: DatePickerState, first: LocalDate, onPick: (LocalDate) -> Unit) {
    val picked = picker.selectedDateMillis?.toPickedDate()?.takeIf { it >= first }
    TextButton(onClick = { picked?.let(onPick) }, enabled = picked != null) {
        Text(QuestlineTheme.words.pickDate)
    }
}

/** Remove, when there is something to remove, and Cancel. */
@Composable
internal fun DismissButtons(onDismiss: () -> Unit, onRemove: (() -> Unit)?) {
    val words = QuestlineTheme.words
    Row {
        if (onRemove != null) TextButton(onClick = onRemove) { Text(words.remove) }
        TextButton(onClick = onDismiss) { Text(words.cancel) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private data class From(val first: LocalDate) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis.toPickedDate() >= first

    override fun isSelectableYear(year: Int) = year >= first.year
}

// The calendar of Material counts every day from midnight in UTC, wherever the user is.
private fun LocalDate.toPickerMillis() = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun Long.toPickedDate() =
    Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date

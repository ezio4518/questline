package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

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
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = selected.toPickerMillis(),
        selectableDates = From(first)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            val picked = picker.selectedDateMillis?.toPickedDate()?.takeIf { it >= first }
            TextButton(onClick = { picked?.let(onPick) }, enabled = picked != null) {
                Text(QuestlineTheme.words.pickDate)
            }
        },
        modifier = modifier,
        dismissButton = { DismissButtons(onDismiss, onRemove) }
    ) {
        // On a phone held sideways, the last weeks would be below the buttons.
        DatePicker(picker, Modifier.verticalScroll(rememberScrollState()))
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

package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlinx.datetime.LocalTime

/**
 * A clock to pick a time of the day. All times in the app are written with am and pm.
 *
 * @param onRemove for a time that can also be none.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(
    title: String,
    time: LocalTime,
    onPick: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null
) {
    val words = QuestlineTheme.words
    val picker = rememberTimePickerState(time.hour, time.minute, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onPick(LocalTime(picker.hour, picker.minute)) }) {
                Text(words.done)
            }
        },
        modifier = modifier,
        dismissButton = { DismissButtons(onDismiss, onRemove) },
        title = { Text(title) },
        text = {
            val scrolling = Modifier.verticalScroll(rememberScrollState())
            if (hasRoomForClock()) TimePicker(picker, scrolling) else TimeInput(picker, scrolling)
        }
    )
}

private val CLOCK_WINDOW = 560.dp

/** A phone held sideways gets two fields to type in. */
@Composable
private fun hasRoomForClock(): Boolean {
    val height = LocalWindowInfo.current.containerSize.height
    return with(LocalDensity.current) { height.toDp() } >= CLOCK_WINDOW
}

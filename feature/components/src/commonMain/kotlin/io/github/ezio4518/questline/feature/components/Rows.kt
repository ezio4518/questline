package io.github.ezio4518.questline.feature.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlin.math.roundToInt

/** Rows that belong together, below a heading. */
@Composable
fun RowGroup(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.titleSmall
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column { content() }
        }
    }
}

/** A row that opens something to change [value]. Without [enabled] it only shows it. */
@Composable
fun ValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    enabled: Boolean = true
) {
    val tap = Modifier.clickable(enabled, role = Role.Button, onClick = onClick)
    RowFrame(title, detail, modifier.then(tap)) {
        Text(
            text = value,
            color = with(MaterialTheme.colorScheme) { if (enabled) primary else onSurfaceVariant },
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/** The whole row switches, and the switch itself only shows the state. */
@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    val toggle = Modifier.toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)
    RowFrame(title, detail, modifier.then(toggle)) {
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** @param fewer what TalkBack says for the minus, and [more] for the plus. */
@Composable
fun NumberRow(
    title: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    fewer: String,
    more: String,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    RowFrame(title, detail, modifier) {
        IconButton(onClick = { onValueChange(value - 1) }, enabled = value > range.first) {
            Icon(QuestlineIcons.Remove, contentDescription = fewer)
        }
        Text(
            text = value.toString(),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleMedium
        )
        IconButton(onClick = { onValueChange(value + 1) }, enabled = value < range.last) {
            Icon(QuestlineIcons.Add, contentDescription = more)
        }
    }
}

/** The change is reported when the finger lets go. Until then only the number follows it. */
@Composable
fun SliderRow(
    title: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    text: (Int) -> String = Int::toString
) {
    var moving by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column(modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(text(moving.roundToInt()), style = MaterialTheme.typography.titleMedium)
        }
        Slider(
            value = moving,
            onValueChange = { moving = it },
            modifier = Modifier.semantics { contentDescription = title },
            onValueChangeFinished = { onValueChange(moving.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
    }
}

/** One of [choices]. The chips go on in the next line when a large font needs the room. */
@Composable
fun <T> ChoiceRow(
    title: String,
    choices: List<T>,
    chosen: T,
    onChoose: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            for (choice in choices) {
                FilterChip(
                    selected = choice == chosen,
                    onClick = { onChoose(choice) },
                    label = { Text(label(choice)) },
                    modifier = Modifier.semantics { role = Role.RadioButton }
                )
            }
        }
    }
}

@Composable
private fun RowFrame(
    title: String,
    detail: String?,
    modifier: Modifier = Modifier,
    control: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) {
                Text(
                    text = detail,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        control()
    }
}

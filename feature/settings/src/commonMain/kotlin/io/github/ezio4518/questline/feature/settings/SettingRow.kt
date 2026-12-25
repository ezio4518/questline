package io.github.ezio4518.questline.feature.settings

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.theme.Spacing

@Composable
internal fun SettingGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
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

/** A row that opens something to change [value]. */
@Composable
internal fun ValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    SettingRow(title, detail, modifier.clickable(role = Role.Button, onClick = onClick)) {
        Text(
            text = value,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/** The whole row switches, and the switch itself only shows the state. */
@Composable
internal fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    val toggle = Modifier.toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)
    SettingRow(title, detail, modifier.then(toggle)) {
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** @param fewer what TalkBack says for the minus, and [more] for the plus. */
@Composable
internal fun NumberRow(
    title: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    fewer: String,
    more: String,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    SettingRow(title, detail, modifier) {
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

/** One of [choices]. The chips go on in the next line when a large font needs the room. */
@Composable
internal fun <T> ChoiceRow(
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
private fun SettingRow(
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

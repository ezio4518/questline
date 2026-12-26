package io.github.ezio4518.questline.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import io.github.ezio4518.questline.core.model.HandleColor
import io.github.ezio4518.questline.core.model.HandleSettings
import io.github.ezio4518.questline.core.model.PanelHealth
import io.github.ezio4518.questline.core.model.PanelProblem
import io.github.ezio4518.questline.core.model.PanelSettings
import io.github.ezio4518.questline.core.model.PanelSide
import io.github.ezio4518.questline.core.words.PanelTexts
import io.github.ezio4518.questline.feature.components.ChoiceRow
import io.github.ezio4518.questline.feature.components.Notice
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.RowGroup
import io.github.ezio4518.questline.feature.components.SliderRow
import io.github.ezio4518.questline.feature.components.SwitchRow
import io.github.ezio4518.questline.feature.components.ValueRow
import io.github.ezio4518.questline.feature.components.theme.Spacing

/** The switch of the edge panel, and the handle once there is one to look at. */
@Composable
internal fun PanelRows(
    state: SettingsState,
    onChange: OnChange,
    onAsk: () -> Unit,
    onBatteryOpen: () -> Unit
) {
    val panel = state.settings.panel
    val health = state.panelHealth
    RowGroup(PanelTexts.TITLE) {
        SwitchRow(
            title = PanelTexts.TITLE,
            checked = panel.isOn,
            onCheckedChange = { on ->
                onChange.panel { it.answered(isOn = on) }
                if (on && !health.isAllowed) onAsk()
            },
            detail = PanelTexts.DETAIL
        )
        if (panel.isOn && !health.isAllowed) {
            Notice(
                text = PanelTexts.NOT_ALLOWED,
                icon = QuestlineIcons.Warning,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onAsk)
                    .padding(Spacing.l)
            )
        }
    }
    if (panel.isOn && health.isAllowed) {
        RowGroup(PanelTexts.HANDLE) {
            Place(panel.handle, onChange)
            Look(panel.handle, onChange)
            if (state.about.handleCanHide) Hiding(panel, onChange)
        }
        Health(health, onBatteryOpen)
    }
}

@Composable
private fun Health(health: PanelHealth, onBatteryOpen: () -> Unit) {
    RowGroup(PanelTexts.HEALTH) {
        if (health.wasStopped) {
            PanelTexts.problem(PanelProblem.STOPPED)?.let {
                Notice(it, QuestlineIcons.Warning, Modifier.padding(Spacing.l))
            }
        }
        val needsSteps = health.wasStopped || !health.isSpared
        ValueRow(
            title = PanelTexts.BATTERY,
            value = if (health.isSpared) PanelTexts.SPARED else PanelTexts.LIMITED,
            onClick = onBatteryOpen,
            detail =
            if (needsSteps) PanelTexts.batterySteps(health.brand) else PanelTexts.SPARED_DETAIL
        )
    }
}

private fun OnChange.panel(change: (PanelSettings) -> PanelSettings) =
    invoke { it.copy(panel = change(it.panel)) }

private fun OnChange.handle(change: (HandleSettings) -> HandleSettings) =
    panel { it.copy(handle = change(it.handle)) }

@Composable
private fun Place(handle: HandleSettings, onChange: OnChange) {
    ChoiceRow(
        title = PanelTexts.SIDE,
        choices = PanelSide.entries,
        chosen = handle.side,
        onChoose = { side -> onChange.handle { it.copy(side = side) } },
        label = PanelTexts::side
    )
    SliderRow(
        title = PanelTexts.POSITION,
        value = handle.position,
        range = HandleSettings.POSITIONS,
        onValueChange = { position -> onChange.handle { it.copy(position = position) } },
        text = PanelTexts::percent
    )
    SliderRow(
        title = PanelTexts.LENGTH,
        value = handle.length,
        range = HandleSettings.LENGTHS,
        onValueChange = { length -> onChange.handle { it.copy(length = length) } }
    )
    SliderRow(
        title = PanelTexts.TOUCH_WIDTH,
        value = handle.touchWidth,
        range = HandleSettings.TOUCH_WIDTHS,
        onValueChange = { width -> onChange.handle { it.copy(touchWidth = width) } }
    )
}

@Composable
private fun Look(handle: HandleSettings, onChange: OnChange) {
    SliderRow(
        title = PanelTexts.VISIBLE_WIDTH,
        value = handle.visibleWidth,
        range = HandleSettings.VISIBLE_WIDTHS,
        onValueChange = { width -> onChange.handle { it.copy(visibleWidth = width) } }
    )
    SliderRow(
        title = PanelTexts.OPACITY,
        value = handle.opacity,
        range = HandleSettings.OPACITIES,
        onValueChange = { opacity -> onChange.handle { it.copy(opacity = opacity) } },
        text = PanelTexts::percent
    )
    ChoiceRow(
        title = PanelTexts.COLOR,
        choices = HandleColor.entries,
        chosen = handle.color,
        onChoose = { color -> onChange.handle { it.copy(color = color) } },
        label = PanelTexts::color
    )
}

@Composable
private fun Hiding(panel: PanelSettings, onChange: OnChange) {
    SwitchRow(
        title = PanelTexts.HIDE_WITH_KEYBOARD,
        checked = panel.hideWithKeyboard,
        onCheckedChange = { on -> onChange.panel { it.copy(hideWithKeyboard = on) } }
    )
    SwitchRow(
        title = PanelTexts.HIDE_IN_FULL_SCREEN,
        checked = panel.hideInFullScreen,
        onCheckedChange = { on -> onChange.panel { it.copy(hideInFullScreen = on) } }
    )
}

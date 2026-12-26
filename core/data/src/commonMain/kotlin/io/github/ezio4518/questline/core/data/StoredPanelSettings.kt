package io.github.ezio4518.questline.core.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.ezio4518.questline.core.model.HandleColor
import io.github.ezio4518.questline.core.model.HandleSettings
import io.github.ezio4518.questline.core.model.PanelSettings
import io.github.ezio4518.questline.core.model.PanelSide

private object PanelKeys {
    val isOn = booleanPreferencesKey("panel_is_on")
    val hideWithKeyboard = booleanPreferencesKey("handle_hide_with_keyboard")
    val hideInFullScreen = booleanPreferencesKey("handle_hide_in_full_screen")
    val isOffered = booleanPreferencesKey("panel_is_offered")
    val side = stringPreferencesKey("handle_side")
    val position = intPreferencesKey("handle_position")
    val length = intPreferencesKey("handle_length")
    val touchWidth = intPreferencesKey("handle_touch_width")
    val visibleWidth = intPreferencesKey("handle_visible_width")
    val opacity = intPreferencesKey("handle_opacity")
    val color = stringPreferencesKey("handle_color")
}

internal fun Preferences.toPanelSettings(): PanelSettings {
    val default = PanelSettings()
    return PanelSettings(
        isOn = this[PanelKeys.isOn] ?: default.isOn,
        handle = toHandleSettings(),
        hideWithKeyboard = this[PanelKeys.hideWithKeyboard] ?: default.hideWithKeyboard,
        hideInFullScreen = this[PanelKeys.hideInFullScreen] ?: default.hideInFullScreen,
        isOffered = this[PanelKeys.isOffered] ?: default.isOffered
    )
}

private fun Preferences.toHandleSettings(): HandleSettings {
    val default = HandleSettings()
    fun number(key: Preferences.Key<Int>, default: Int, range: IntRange) =
        (this[key] ?: default).coerceIn(range)
    return HandleSettings(
        side = PanelSide.entries.find { it.name == this[PanelKeys.side] } ?: default.side,
        position = number(PanelKeys.position, default.position, HandleSettings.POSITIONS),
        length = number(PanelKeys.length, default.length, HandleSettings.LENGTHS),
        touchWidth = number(PanelKeys.touchWidth, default.touchWidth, HandleSettings.TOUCH_WIDTHS),
        visibleWidth =
        number(PanelKeys.visibleWidth, default.visibleWidth, HandleSettings.VISIBLE_WIDTHS),
        opacity = number(PanelKeys.opacity, default.opacity, HandleSettings.OPACITIES),
        color = HandleColor.entries.find { it.name == this[PanelKeys.color] } ?: default.color
    )
}

internal fun MutablePreferences.savePanel(settings: PanelSettings) {
    this[PanelKeys.isOn] = settings.isOn
    this[PanelKeys.hideWithKeyboard] = settings.hideWithKeyboard
    this[PanelKeys.hideInFullScreen] = settings.hideInFullScreen
    this[PanelKeys.isOffered] = settings.isOffered
    this[PanelKeys.side] = settings.handle.side.name
    this[PanelKeys.position] = settings.handle.position
    this[PanelKeys.length] = settings.handle.length
    this[PanelKeys.touchWidth] = settings.handle.touchWidth
    this[PanelKeys.visibleWidth] = settings.handle.visibleWidth
    this[PanelKeys.opacity] = settings.handle.opacity
    this[PanelKeys.color] = settings.handle.color.name
}

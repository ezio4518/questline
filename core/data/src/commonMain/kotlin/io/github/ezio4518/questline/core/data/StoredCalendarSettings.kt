package io.github.ezio4518.questline.core.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarSettings
import io.github.ezio4518.questline.core.model.EventId

private object CalendarKeys {
    val isOn = booleanPreferencesKey("calendar_is_on")
    val chosen = stringSetPreferencesKey("calendar_chosen")
    val isOffered = booleanPreferencesKey("calendar_is_offered")
    val asked = stringSetPreferencesKey("calendar_asked_events")
}

internal fun Preferences.toCalendarSettings(): CalendarSettings {
    val default = CalendarSettings()
    return CalendarSettings(
        isOn = this[CalendarKeys.isOn] ?: default.isOn,
        chosen = this[CalendarKeys.chosen]?.map(::CalendarId)?.toSet(),
        isOffered = this[CalendarKeys.isOffered] ?: default.isOffered,
        asked = this[CalendarKeys.asked].orEmpty().map(::EventId).toSet()
    )
}

internal fun MutablePreferences.saveCalendar(settings: CalendarSettings) {
    this[CalendarKeys.isOn] = settings.isOn
    this[CalendarKeys.isOffered] = settings.isOffered
    this[CalendarKeys.asked] = settings.asked.map { it.value }.toSet()
    val chosen = settings.chosen
    if (chosen == null) {
        remove(CalendarKeys.chosen)
    } else {
        this[CalendarKeys.chosen] = chosen.map { it.value }.toSet()
    }
}

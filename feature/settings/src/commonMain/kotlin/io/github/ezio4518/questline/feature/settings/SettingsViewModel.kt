package io.github.ezio4518.questline.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.CalendarFeed
import io.github.ezio4518.questline.core.data.CalendarState
import io.github.ezio4518.questline.core.data.NoticeCare
import io.github.ezio4518.questline.core.data.PanelCare
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.NoticeHealth
import io.github.ezio4518.questline.core.model.PanelHealth
import io.github.ezio4518.questline.feature.components.asScreenState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * What the app knows about itself and the phone.
 *
 * @property handleCanHide Android tells the handle about other apps only from Android 11 on.
 * @property alarmsNeedPermission from Android 12 on, the user has to allow alarms on the minute.
 */
@Immutable
data class AboutApp(
    val version: String,
    val hasWallpaperColors: Boolean,
    val handleCanHide: Boolean = true,
    val alarmsNeedPermission: Boolean = true
)

/** @property notSaved the last change got lost, for example because the phone's storage is full. */
@Immutable
data class SettingsState(
    val settings: AppSettings,
    val about: AboutApp,
    val notSaved: Boolean = false,
    val panelHealth: PanelHealth = PanelHealth(),
    val noticeHealth: NoticeHealth = NoticeHealth(),
    val calendar: CalendarState = CalendarState(CalendarSnapshot.Off)
)

/** A change is stored at once. There is no save button. */
class SettingsViewModel(
    private val repository: SettingsRepository,
    private val panelCare: PanelCare,
    private val noticeCare: NoticeCare,
    private val calendar: CalendarFeed,
    about: AboutApp,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val notSaved = MutableStateFlow(false)

    val state: StateFlow<SettingsState?> =
        combine(
            repository.settings,
            notSaved,
            panelCare.health,
            noticeCare.health,
            calendar.state
        ) { settings, notSaved, panel, notices, calendar ->
            SettingsState(settings, about, notSaved, panel, notices, calendar)
        }.asScreenState(viewModelScope, worker)

    fun askForPanel() = panelCare.askToShow()

    fun openBatterySettings() = panelCare.openBatterySettings()

    fun openNotificationSettings() = noticeCare.openNotificationSettings()

    fun openAlarmSettings() = noticeCare.openAlarmSettings()

    fun checkPhone() {
        panelCare.check()
        noticeCare.check()
        calendar.check()
    }

    fun change(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch { notSaved.value = !repository.update(change) }
    }
}

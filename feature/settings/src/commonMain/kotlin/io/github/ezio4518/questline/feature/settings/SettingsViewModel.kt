package io.github.ezio4518.questline.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.feature.components.asScreenState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** What the app knows about itself and the phone. */
@Immutable
data class AboutApp(val version: String, val hasWallpaperColors: Boolean)

/** @property notSaved the last change got lost, for example because the phone's storage is full. */
@Immutable
data class SettingsState(
    val settings: AppSettings,
    val about: AboutApp,
    val notSaved: Boolean = false
)

/** A change is stored at once. There is no save button. */
class SettingsViewModel(
    private val repository: SettingsRepository,
    about: AboutApp,
    worker: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val notSaved = MutableStateFlow(false)

    val state: StateFlow<SettingsState?> =
        combine(repository.settings, notSaved) { settings, notSaved ->
            SettingsState(settings, about, notSaved)
        }.asScreenState(viewModelScope, worker)

    fun change(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch { notSaved.value = !repository.update(change) }
    }
}

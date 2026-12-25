package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.model.AppSettings
import kotlinx.coroutines.flow.Flow

/** The one way to the stored settings. */
interface SettingsRepository {
    val settings: Flow<AppSettings>

    /**
     * @param change gets the settings as they are stored now, so two quick changes can't undo each
     * other.
     * @return false when it couldn't be saved.
     */
    suspend fun update(change: (AppSettings) -> AppSettings): Boolean
}

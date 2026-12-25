package io.github.ezio4518.questline.core.testing

import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class InMemorySettingsRepository(start: AppSettings = AppSettings()) : SettingsRepository {
    override val settings = MutableStateFlow(start)

    /** Every change is refused, as on a full disk. */
    var isFull = false

    override suspend fun update(change: (AppSettings) -> AppSettings): Boolean {
        if (!isFull) settings.update(change)
        return !isFull
    }
}

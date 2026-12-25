package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.logging.Logger

/** Call it once for the whole app. A second open copy of the same file throws. */
fun openSettingsRepository(logger: Logger): SettingsRepository =
    StoredSettingsRepository({ "${appFolder()}/$SETTINGS_NAME" }, logger)

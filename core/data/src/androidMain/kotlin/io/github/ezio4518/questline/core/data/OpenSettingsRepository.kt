package io.github.ezio4518.questline.core.data

import android.content.Context
import io.github.ezio4518.questline.core.logging.Logger

/** Call it once for the whole app. A second open copy of the same file throws. */
fun openSettingsRepository(
    context: Context,
    logger: Logger,
    fileName: String = SETTINGS_NAME
): SettingsRepository = StoredSettingsRepository(
    { context.applicationContext.filesDir.resolve(fileName).path },
    logger
)

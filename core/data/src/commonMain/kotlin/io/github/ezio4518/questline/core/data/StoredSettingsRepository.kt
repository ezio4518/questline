package io.github.ezio4518.questline.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.logging.error
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.NoticeKind
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.model.WordingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalTime
import okio.Path.Companion.toPath

internal const val SETTINGS_NAME = "settings.preferences_pb"

/** [SettingsRepository] in a small file. A broken file starts again with the defaults. */
internal class StoredSettingsRepository(
    private val store: DataStore<Preferences>,
    private val logger: Logger
) : SettingsRepository {
    /** @param path is asked for on the first read, because to find a folder can be slow. */
    constructor(path: () -> String, logger: Logger) : this(
        PreferenceDataStoreFactory.createWithPath(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
        ) { path().toPath() },
        logger
    )

    override val settings: Flow<AppSettings> = store.data
        .catch { e ->
            if (e !is IOException) throw e
            logger.error(Event.SETTINGS_NOT_READ, e)
            emit(emptyPreferences())
        }
        .map { it.toModel() }
        .distinctUntilChanged()

    override suspend fun update(change: (AppSettings) -> AppSettings): Boolean = try {
        store.edit { it.save(change(it.toModel())) }
        true
    } catch (e: IOException) {
        logger.error(Event.SETTINGS_NOT_SAVED, e)
        false
    }
}

private object Keys {
    val dayBoundary = stringPreferencesKey("day_boundary")
    val wake = stringPreferencesKey("wake")
    val sleep = stringPreferencesKey("sleep")
    val mainQuestCap = intPreferencesKey("main_quest_cap")
    val escalation = booleanPreferencesKey("escalation")
    val autoRollover = booleanPreferencesKey("auto_rollover")
    val theme = stringPreferencesKey("theme")
    val wallpaperColors = booleanPreferencesKey("wallpaper_colors")
    val wording = stringPreferencesKey("wording")
    val shareUsage = booleanPreferencesKey("share_usage")
    val mutedNotices = stringSetPreferencesKey("muted_notices")
}

/** A value that this version doesn't know, for example from a newer one, becomes the default. */
private fun Preferences.toModel(): AppSettings {
    val default = AppSettings()
    return AppSettings(
        rules = Settings(
            dayBoundary = time(Keys.dayBoundary) ?: default.rules.dayBoundary,
            wake = time(Keys.wake) ?: default.rules.wake,
            sleep = time(Keys.sleep) ?: default.rules.sleep,
            mainQuestCap = (this[Keys.mainQuestCap] ?: default.rules.mainQuestCap)
                .coerceIn(Settings.MIN_MAIN_QUEST_CAP, Settings.MAX_MAIN_QUEST_CAP),
            escalation = this[Keys.escalation] ?: default.rules.escalation,
            autoRollover = this[Keys.autoRollover] ?: default.rules.autoRollover
        ),
        theme = ThemeMode.entries.find { it.name == this[Keys.theme] } ?: default.theme,
        wallpaperColors = this[Keys.wallpaperColors] ?: default.wallpaperColors,
        wording = WordingMode.entries.find { it.name == this[Keys.wording] } ?: default.wording,
        shareUsage = this[Keys.shareUsage] ?: default.shareUsage,
        panel = toPanelSettings(),
        calendar = toCalendarSettings(),
        mutedNotices = this[Keys.mutedNotices].orEmpty()
            .mapNotNull { name -> NoticeKind.entries.find { it.name == name } }.toSet()
    )
}

private fun Preferences.time(key: Preferences.Key<String>): LocalTime? =
    this[key]?.let(LocalTime.Formats.ISO::parseOrNull)

private fun MutablePreferences.save(settings: AppSettings) {
    this[Keys.dayBoundary] = settings.rules.dayBoundary.toString()
    this[Keys.wake] = settings.rules.wake.toString()
    this[Keys.sleep] = settings.rules.sleep.toString()
    this[Keys.mainQuestCap] = settings.rules.mainQuestCap
    this[Keys.escalation] = settings.rules.escalation
    this[Keys.autoRollover] = settings.rules.autoRollover
    this[Keys.theme] = settings.theme.name
    this[Keys.wallpaperColors] = settings.wallpaperColors
    this[Keys.wording] = settings.wording.name
    this[Keys.shareUsage] = settings.shareUsage
    this[Keys.mutedNotices] = settings.mutedNotices.map { it.name }.toSet()
    savePanel(settings.panel)
    saveCalendar(settings.calendar)
}

package io.github.ezio4518.questline.core.model

/** Everything that the user can set. The defaults are the ones in the product spec. */
data class AppSettings(
    val rules: Settings = Settings(),
    val theme: ThemeMode = ThemeMode.DARK,
    /** The colours of the wallpaper in place of Questline's own. Only Android 12 and later. */
    val wallpaperColors: Boolean = true,
    val wording: WordingMode = WordingMode.GEN_Z,
    /** Whether the app may report which features are used. */
    val shareUsage: Boolean = true,
    val panel: PanelSettings = PanelSettings(),
    val calendar: CalendarSettings = CalendarSettings(),
    /** The ones that the user turned off, so that a new kind starts turned on. */
    val mutedNotices: Set<NoticeKind> = emptySet()
)

enum class ThemeMode { SYSTEM, DARK, LIGHT }

enum class WordingMode { GEN_Z, CLASSIC }

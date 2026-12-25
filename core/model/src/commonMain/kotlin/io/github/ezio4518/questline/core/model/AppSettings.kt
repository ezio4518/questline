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
    val panel: PanelSettings = PanelSettings()
)

/** @property isOn off until the user asks for it, because it needs a permission first. */
data class PanelSettings(val isOn: Boolean = false)

enum class ThemeMode { SYSTEM, DARK, LIGHT }

enum class WordingMode { GEN_Z, CLASSIC }

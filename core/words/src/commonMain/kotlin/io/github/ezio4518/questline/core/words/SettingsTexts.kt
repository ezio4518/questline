package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.model.WordingMode

/** The texts of the Settings screen. They are plain in every wording mode. */
class SettingsTexts internal constructor(words: Words) {
    val title = "Settings"

    val day = "Day"
    val dayBoundary = "Day starts at"
    val dayBoundaryDetail = "Unfinished tasks move on at this time"
    val wake = "Wake up"
    val sleep = "Sleep"
    val mainCap = "${words.tier(Tier.MAIN)} limit"
    val mainCapDetail = "More than this only shows a warning"
    val fewer = "Fewer"
    val more = "More"

    val behaviour = "Behaviour"
    val escalation = "Push escalation"
    val escalationDetail =
        "The second push moves a task to ${words.tier(Tier.MAIN)}, the third asks for a decision"
    val autoRollover = "Automatic rollover"
    val autoRolloverDetail = "Unfinished tasks move to the next day by themselves"

    val appearance = "Appearance"
    val theme = "Theme"
    val wallpaperColors = "Material You"
    val wallpaperColorsDetail = "Colours from your wallpaper"
    val wording = "Wording"

    val data = "Data"
    val shareUsage = "Share anonymous usage"
    val shareUsageDetail =
        "Which features get used, and crashes. Never your tasks, notes or calendar."

    val about = "About"

    fun theme(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> "System"
        ThemeMode.DARK -> "Dark"
        ThemeMode.LIGHT -> "Light"
    }

    fun wording(mode: WordingMode): String = when (mode) {
        WordingMode.GEN_Z -> "Gen Z"
        WordingMode.CLASSIC -> "Classic"
    }

    fun version(name: String): String = "Questline $name"
}

val Words.settings: SettingsTexts get() = SettingsTexts(this)

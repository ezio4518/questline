package io.github.ezio4518.questline.core.model

import kotlinx.datetime.LocalTime

/** The settings that the rules read. The defaults are the ones in the product spec. */
data class Settings(
    val dayBoundary: LocalTime = LocalTime(hour = 4, minute = 0),
    val wake: LocalTime = LocalTime(hour = 7, minute = 0),
    val sleep: LocalTime = LocalTime(hour = 23, minute = 30),
    val mainQuestCap: Int = 5,
    val escalation: Boolean = true,
    val autoRollover: Boolean = true
) {
    init {
        require(mainQuestCap in MIN_MAIN_QUEST_CAP..MAX_MAIN_QUEST_CAP) {
            "mainQuestCap must be $MIN_MAIN_QUEST_CAP to $MAX_MAIN_QUEST_CAP, got $mainQuestCap"
        }
    }

    companion object {
        const val MIN_MAIN_QUEST_CAP = 3
        const val MAX_MAIN_QUEST_CAP = 8
    }
}

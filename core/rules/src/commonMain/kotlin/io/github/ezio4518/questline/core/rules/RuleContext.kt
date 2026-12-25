package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.ChecklistItem
import io.github.ezio4518.questline.core.model.DayRecord
import io.github.ezio4518.questline.core.model.DayState
import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.Task

/** Everything the rules may read. */
data class State(
    val tasks: List<Task> = emptyList(),
    val pushes: List<PushEvent> = emptyList(),
    val checklist: List<ChecklistItem> = emptyList(),
    val day: DayState = DayState(),
    val records: List<DayRecord> = emptyList(),
    val settings: Settings = Settings()
)

/** The numbers behind the rules. They are parameters, so tuning one is not a code change. */
data class Thresholds(
    val promoteAtPush: Int = 2,
    val finalBossAtPush: Int = Task.MAX_PUSH_COUNT,
    val bonusToVaultAfterDays: Int = 3,
    val catchUpAfterMissedDays: Int = 2,
    val showStreakFrom: Int = 3,
    val noticesPerDay: Int = 6,
    val nudgesStopAfterDays: Int = 3
) {
    init {
        require(promoteAtPush in 1 until finalBossAtPush) { "Promotion comes before Final Boss" }
        require(finalBossAtPush <= Task.MAX_PUSH_COUNT) { "A task can't count that many pushes" }
    }
}

/** What a rule needs from outside. A test passes a fixed time and ids that count up. */
class RuleContext(val now: Now, val thresholds: Thresholds = Thresholds(), val newId: () -> String)

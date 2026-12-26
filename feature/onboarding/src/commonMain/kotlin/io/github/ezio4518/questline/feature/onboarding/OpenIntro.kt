package io.github.ezio4518.questline.feature.onboarding

import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.model.Intro
import kotlinx.coroutines.flow.first

/** Opens the pages for a new user. Who used an older version knows the app already. */
suspend fun SettingsRepository.openIntroForNewUser(quests: Quests) {
    if (settings.first().intro != Intro.UNKNOWN) return
    val hasTasks = quests.snapshots.first().state.tasks.isNotEmpty()
    update {
        val knowsApp = hasTasks || !it.panel.isOffered || !it.calendar.isOffered
        it.copy(intro = if (knowsApp) Intro.DONE else Intro.OPEN)
    }
}

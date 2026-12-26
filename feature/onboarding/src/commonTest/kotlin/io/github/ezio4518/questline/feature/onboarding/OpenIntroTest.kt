package io.github.ezio4518.questline.feature.onboarding

import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.Intro
import io.github.ezio4518.questline.core.model.PanelSettings
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class OpenIntroTest {
    private val clock = FakeClock(Instant.parse("2026-12-24T10:00:00Z"))

    private suspend fun TestScope.introAfter(before: AppSettings, task: String? = null): Intro {
        val settings = InMemorySettingsRepository(before)
        val quests =
            testQuests(InMemoryTaskRepository(), backgroundScope, clock, settings = settings)
        if (task != null) {
            quests.send(Command.Add(parseQuickAdd(task, quests.today()).toNewTask()))
        }
        settings.openIntroForNewUser(quests)
        return settings.settings.value.intro
    }

    @Test
    fun aNewUserSeesThePages() = runTest {
        assertEquals(Intro.OPEN, introAfter(AppSettings()))
    }

    @Test
    fun aUserOfAnOlderVersionDoesNot() = runTest {
        assertEquals(Intro.DONE, introAfter(AppSettings(), task = "Gym"))
        val answered = AppSettings(panel = PanelSettings(isOffered = false))
        assertEquals(Intro.DONE, introAfter(answered))
    }

    @Test
    fun theAnswerStays() = runTest {
        assertEquals(Intro.DONE, introAfter(AppSettings(intro = Intro.DONE)))
        assertEquals(Intro.OPEN, introAfter(AppSettings(intro = Intro.OPEN), task = "Gym"))
    }
}

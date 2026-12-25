package io.github.ezio4518.questline.panel

import io.github.ezio4518.questline.core.analytics.AnalyticsTracker
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.Surface
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.NewTask
import io.github.ezio4518.questline.core.rules.TaskDetails
import io.github.ezio4518.questline.core.testing.FakeClock
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import io.github.ezio4518.questline.core.testing.InMemoryTaskRepository
import io.github.ezio4518.questline.core.testing.testQuests
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PanelVisitTest {
    private val clock = FakeClock(Instant.parse("2026-12-25T10:00:00Z"))
    private val settings = InMemorySettingsRepository()
    private val events = mutableListOf<String>()
    private var now = 0L
    private lateinit var quests: Quests
    private lateinit var visit: PanelVisit

    private fun runVisit(test: suspend TestScope.() -> Unit) = runTest {
        quests = testQuests(InMemoryTaskRepository(), backgroundScope, clock, settings = settings)
        val tracker = AnalyticsTracker(quests, settings) { events += it.toString() }
        visit = PanelVisit(backgroundScope, quests, tracker, now = { now })
        visit.startIn(backgroundScope)
        runCurrent()
        test()
    }

    private suspend fun TestScope.addOn(surface: Surface) {
        val task = NewTask(TaskDetails("Gym"), LocalDate(2026, 12, 25), Tier.SIDE)
        quests.send(Command.Add(task), surface)
        runCurrent()
    }

    @Test
    fun onlyTheFirstActionInThePanelCounts() = runVisit {
        visit.open()
        runCurrent()
        now = 400
        addOn(Surface.APP)
        now = 900
        addOn(Surface.PANEL)
        now = 2_000
        addOn(Surface.PANEL)
        visit.end()
        runCurrent()
        assertEquals(
            listOf("panel_opened {time_to_first_action_ms=900, closed_without_action=false}"),
            events
        )
    }

    @Test
    fun aLookWithoutAnActionIsAVisitAndAPullThatGoesBackIsNone() = runVisit {
        visit.end()
        visit.open()
        visit.end()
        runCurrent()
        assertEquals(listOf("panel_opened {closed_without_action=true}"), events)
    }
}

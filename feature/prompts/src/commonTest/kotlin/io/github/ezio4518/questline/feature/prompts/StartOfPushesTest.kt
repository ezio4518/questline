package io.github.ezio4518.questline.feature.prompts

import io.github.ezio4518.questline.core.model.PushEvent
import io.github.ezio4518.questline.core.model.PushEventId
import io.github.ezio4518.questline.core.model.TaskId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class StartOfPushesTest {
    private fun day(day: Int) = LocalDate(2026, 12, day)

    private fun push(from: Int, to: Int) = PushEvent(
        id = PushEventId("$from"),
        taskId = TaskId("a"),
        at = Instant.parse("2026-12-${from}T12:00:00Z"),
        fromDate = day(from),
        toDate = day(to),
        auto = true
    )

    @Test
    fun threePushesInARow() {
        assertEquals(day(21), listOf(push(21, 22), push(22, 23), push(23, 24)).startOfLast(3))
    }

    @Test
    fun theBlockedThirdPushIsNotInTheHistory() {
        assertEquals(day(22), listOf(push(22, 23), push(23, 24)).startOfLast(3))
    }

    @Test
    fun pushesBeforeTheLastDecisionDoNotCount() {
        assertEquals(day(22), listOf(push(14, 15), push(22, 23), push(23, 24)).startOfLast(3))
    }

    @Test
    fun noHistory() {
        assertNull(emptyList<PushEvent>().startOfLast(3))
    }
}

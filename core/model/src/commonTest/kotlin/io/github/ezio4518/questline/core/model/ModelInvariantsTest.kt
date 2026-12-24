package io.github.ezio4518.questline.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

class ModelInvariantsTest {
    private val thursday = LocalDate(2026, 12, 24)
    private val friday = LocalDate(2026, 12, 25)
    private val noon = Instant.fromEpochSeconds(1_798_112_400)

    @Test
    fun idsAndRanksCanNotBeBlank() {
        val makers = mapOf<String, (String) -> Any>(
            "TaskId" to { TaskId(it) },
            "PushEventId" to { PushEventId(it) },
            "ChecklistItemId" to { ChecklistItemId(it) },
            "EventId" to { EventId(it) },
            "CalendarId" to { CalendarId(it) },
            "Rank" to { Rank(it) }
        )
        for ((name, make) in makers) {
            assertFailsWith<IllegalArgumentException>(name) { make(" ") }
        }
    }

    @Test
    fun aRankFitsBetweenTwoOthers() {
        val ranks = listOf(Rank("b"), Rank("an"), Rank("a"))

        assertEquals(listOf("a", "an", "b"), ranks.sorted().map { it.value })
    }

    @Test
    fun aRankLeavesRoomBelowItself() {
        for (value in listOf("", "0", "a0", "A", "a b", "é")) {
            assertFailsWith<IllegalArgumentException>("rank '$value'") { Rank(value) }
        }
    }

    @Test
    fun aDayIsACleanSweepOnlyWithEveryMainQuestDone() {
        val cases = mapOf((0 to 0) to false, (2 to 1) to false, (2 to 2) to true)
        for ((counts, sweep) in cases) {
            val (total, done) = counts
            assertEquals(sweep, DayRecord(thursday, total, done).isCleanSweep, "$done of $total")
        }
        assertFailsWith<IllegalArgumentException> { DayRecord(thursday, 1, 2) }
    }

    @Test
    fun mainQuestCapIs3To8() {
        for (cap in listOf(3, 5, 8)) {
            assertEquals(cap, Settings(mainQuestCap = cap).mainQuestCap)
        }
        for (cap in listOf(2, 9)) {
            assertFailsWith<IllegalArgumentException>("cap $cap") { Settings(mainQuestCap = cap) }
        }
    }

    @Test
    fun aPushMovesToALaterDay() {
        val push = PushEvent(
            id = PushEventId("push-1"),
            taskId = TaskId("task-1"),
            at = noon,
            fromDate = thursday,
            toDate = friday,
            auto = false
        )

        assertFailsWith<IllegalArgumentException>("same day") { push.copy(toDate = thursday) }
        assertFailsWith<IllegalArgumentException>("back a day") {
            push.copy(fromDate = friday, toDate = thursday)
        }
    }

    @Test
    fun aRepeatNeedsADay() {
        assertEquals(1, RepeatRule(setOf(DayOfWeek.MONDAY)).days.size)
        assertFailsWith<IllegalArgumentException> { RepeatRule(emptySet()) }
    }

    @Test
    fun aChecklistItemNeedsATitle() {
        assertFailsWith<IllegalArgumentException> {
            ChecklistItem(ChecklistItemId("item-1"), TaskId("task-1"), " ", Rank("a"))
        }
    }

    @Test
    fun aTimedEventCanNotEndBeforeItStarts() {
        assertEquals(noon, EventTime.Timed(noon, noon).end)
        assertFailsWith<IllegalArgumentException> { EventTime.Timed(noon, noon - 1.hours) }
    }

    @Test
    fun anAllDayEventCoversAtLeastOneDay() {
        assertEquals(friday, EventTime.AllDay(thursday, friday).end)
        assertFailsWith<IllegalArgumentException> { EventTime.AllDay(thursday, thursday) }
    }
}

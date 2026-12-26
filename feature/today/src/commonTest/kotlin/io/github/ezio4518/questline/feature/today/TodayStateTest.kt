package io.github.ezio4518.questline.feature.today

import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.State
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus

class TodayStateTest {
    private val now = sampleNow()
    private val fake = FakeToday(now)

    private fun today(state: State, calendar: CalendarSnapshot = CalendarSnapshot.Off) =
        todayState(state, calendar, now, name = null)

    private fun TodayState.titles(tier: Tier) =
        tiers.single { it.key == tier }.tasks.map { it.title }

    private fun TodayState.idOf(title: String) =
        (tiers.flatMap { it.tasks } + done).single { it.title == title }.id

    private fun add(text: String) {
        fake.send(Command.Add(parseQuickAdd(text, now.today).toNewTask()))
    }

    @Test
    fun aDoneTaskMovesToTheFoldAndBack() {
        val id = fake.today.idOf("Submit visa form")

        fake.send(Command.Complete(id))
        assertEquals("Submit visa form", fake.today.done.first().title)
        assertFalse("Submit visa form" in fake.today.titles(Tier.MAIN))
        assertEquals(2, fake.today.mainDone)

        fake.send(Command.Reopen(id))
        assertEquals("Submit visa form", fake.today.titles(Tier.MAIN).first())
        assertEquals(1, fake.today.mainDone)
    }

    @Test
    fun aNewTaskLandsInItsTierAndDay() {
        add("water plants")
        add("call the bank !")
        add("pay rent tmrw")
        assertEquals("water plants", fake.today.titles(Tier.SIDE).last())
        assertEquals("call the bank", fake.today.titles(Tier.MAIN).last())
        assertFalse(fake.today.tiers.any { list -> list.tasks.any { it.title == "pay rent" } })
        assertEquals(listOf("pay rent"), fake.today.tomorrow.map { it.title })
    }

    @Test
    fun theFoldHoldsOnlyWhatWasDoneToday() {
        val state = fakeState(now)
        assertEquals(
            listOf("Pay electricity bill", "Morning run 5k"),
            today(state).done.map { it.title }
        )

        val yesterday = state.copy(
            tasks = state.tasks.map { task ->
                val done = task.status as? TaskStatus.Done
                if (done == null) task else task.copy(status = done.copy(at = done.at - 1.days))
            }
        )
        assertEquals(emptyList(), today(yesterday).done)
    }

    @Test
    fun aBrokenCalendarNeverLooksLikeAFreeDay() {
        val problem = CalendarProblem.NOT_ALLOWED
        val expired = today(fakeState(now), CalendarSnapshot.Broken(problem))
        assertEquals(problem, expired.calendarProblem)
        assertNull(expired.freeTime)

        val connected = today(fakeState(now), CalendarSnapshot.Connected(emptyList()))
        assertNull(connected.calendarProblem)
        assertNotNull(connected.freeTime)
    }

    @Test
    fun theNextEventCountsDown() {
        val next = assertNotNull(fake.today.upNext)
        assertEquals("Design review", next.title)
        assertEquals(38.minutes, next.untilStart)
        assertEquals(listOf("Ananya's birthday"), fake.today.allDay)
    }

    @Test
    fun theStackedNoticeStartsAboveTheCap() {
        repeat(2) { add("main $it !") }
        assertEquals(5, fake.today.titles(Tier.MAIN).size)
        assertNull(fake.today.stackedCap)
        add("one more !")
        assertEquals(5, fake.today.stackedCap)
    }

    @Test
    fun aTaskLeftByAnEarlierDayIsNeverHidden() {
        val yesterday = now.today.minus(1, DateTimeUnit.DAY)
        val old = fakeState(now).tasks.first().copy(plannedDate = yesterday)
        val withoutRollover = Settings(autoRollover = false)

        val onlyOld = today(State(listOf(old), settings = withoutRollover))
        assertEquals(listOf(old.title), onlyOld.titles(Tier.MAIN))
        assertFalse(onlyOld.isEmpty)

        val doneToday = fakeState(now).tasks.first { it.status is TaskStatus.Done }
        val restIsDone = today(State(listOf(old, doneToday), settings = withoutRollover))
        assertEquals(restIsDone.mainTotal, restIsDone.mainDone)
        assertFalse(restIsDone.isSwept)
    }

    @Test
    fun theDayIsSweptOnceAllOfTheFirstTierIsDone() {
        assertFalse(fake.today.isSwept)
        for (task in fake.today.tiers.first().tasks) fake.send(Command.Complete(task.id))
        assertTrue(fake.today.isSwept)
        assertEquals(5, fake.today.streak)
        assertFalse(today(State()).isSwept)
        assertTrue(today(State()).isEmpty)
    }
}

package io.github.ezio4518.questline.core.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

class NowTest {
    private val kolkata = TimeZone.of("Asia/Kolkata")
    private val newYork = TimeZone.of("America/New_York")

    private fun now(time: String, zone: TimeZone = kolkata, boundary: LocalTime = LocalTime(4, 0)) =
        Now(Instant.parse(time), zone, boundary)

    @Test
    fun theDayStartsAtTheBoundary() {
        val cases = mapOf(
            "2026-12-24T23:59:59+05:30" to LocalDate(2026, 12, 24),
            "2026-12-25T00:00:00+05:30" to LocalDate(2026, 12, 24),
            "2026-12-25T03:59:59+05:30" to LocalDate(2026, 12, 24),
            "2026-12-25T04:00:00+05:30" to LocalDate(2026, 12, 25),
            "2027-01-01T02:00:00+05:30" to LocalDate(2026, 12, 31)
        )
        for ((time, day) in cases) {
            assertEquals(day, now(time).today, time)
        }
    }

    @Test
    fun theUserCanMoveTheBoundary() {
        val time = "2026-12-25T01:00:00+05:30"

        assertEquals(LocalDate(2026, 12, 25), now(time, boundary = LocalTime(0, 0)).today)
        assertEquals(LocalDate(2026, 12, 24), now(time, boundary = LocalTime(2, 0)).today)
    }

    @Test
    fun theDayFollowsThePhonesTimeZone() {
        val time = "2026-12-24T23:00:00Z"

        assertEquals(LocalDate(2026, 12, 25), now(time, kolkata).today)
        assertEquals(LocalDate(2026, 12, 24), now(time, newYork).today)
    }

    @Test
    fun aDayIs23HoursWhenClocksGoForwardAnd25WhenTheyGoBack() {
        // US clocks change on Mar 14 and Nov 7, 2027, at 02:00.
        val cases = mapOf("2027-03-13T04:00:00-05:00" to 23, "2027-11-06T04:00:00-04:00" to 25)
        for ((start, hours) in cases) {
            val now = now(start, newYork)
            assertEquals(hours.hours, now.nextDayStart - now.instant, start)
        }
    }

    @Test
    fun theDayNeverGoesBackWhenClocksDo() {
        // 01:00 to 02:00 happens twice on this night, and the boundary is inside it.
        val firstPass = now("2027-11-07T01:30:00-04:00", newYork, LocalTime(1, 30))
        val secondPass = firstPass.copy(instant = firstPass.instant + 40.minutes)

        assertEquals(LocalDate(2027, 11, 7), firstPass.today)
        assertEquals(LocalDate(2027, 11, 7), secondPass.today)
    }
}

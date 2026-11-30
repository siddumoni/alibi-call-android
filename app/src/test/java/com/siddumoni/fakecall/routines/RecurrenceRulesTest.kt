package com.siddumoni.fakecall.routines

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

class RecurrenceRulesTest {
    private val india = ZoneId.of("Asia/Kolkata")
    private val newYork = ZoneId.of("America/New_York")

    @Test
    fun weekdaysRingTodayWhenTheTimeIsStillAhead() {
        // Monday 2 November 2026.
        assertNext("2026-11-02T17:30", rule(weekdays, "17:30"), now = "2026-11-02T09:00")
    }

    @Test
    fun weekdaysSkipTheWeekend() {
        // Friday after the time has passed.
        assertNext("2026-11-09T17:30", rule(weekdays, "17:30"), now = "2026-11-06T17:30")
    }

    @Test
    fun aSingleWeekdayComesBackAWeekLater() {
        assertNext("2026-11-08T19:00", rule(setOf(DayOfWeek.SUNDAY), "19:00"), now = "2026-11-01T19:00:01")
    }

    @Test
    fun chosenDaysAreTakenInOrder() {
        val rule = rule(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), "08:00")

        assertNext("2026-11-04T08:00", rule, now = "2026-11-02T08:00")
        assertNext("2026-11-06T08:00", rule, now = "2026-11-04T08:00")
    }

    @Test
    fun aHandledDateDoesNotRingAgain() {
        val rule = rule(weekdays, "17:30").copy(lastHandledDate = LocalDate.parse("2026-11-02"))

        assertNext("2026-11-03T17:30", rule, now = "2026-11-02T09:00")
    }

    @Test
    fun aHandledDateFromAWrongClockIsIgnored() {
        val rule = rule(weekdays, "17:30").copy(lastHandledDate = LocalDate.parse("2030-01-01"))

        assertNext("2026-11-02T17:30", rule, now = "2026-11-02T09:00")
    }

    @Test
    fun theTimeFollowsThePhoneTimeZone() {
        val rule = rule(weekdays, "17:30")
        val now = LocalDateTime.parse("2026-11-02T00:00").atZone(india).toInstant()

        val inIndia = RecurrenceRules.nextOccurrence(rule, now, india)
        val inNewYork = RecurrenceRules.nextOccurrence(rule, now, newYork)

        assertEquals(LocalTime.of(17, 30), inIndia?.atZone(india)?.toLocalTime())
        assertEquals(LocalTime.of(17, 30), inNewYork?.atZone(newYork)?.toLocalTime())
    }

    @Test
    fun aTimeSkippedByDaylightSavingRingsAfterTheGap() {
        // Clocks jump from 02:00 to 03:00 on Sunday 14 March 2027.
        val now = LocalDateTime.parse("2027-03-14T00:00").atZone(newYork).toInstant()

        val next = RecurrenceRules.nextOccurrence(rule(setOf(DayOfWeek.SUNDAY), "02:30"), now, newYork)

        assertEquals(LocalDateTime.parse("2027-03-14T03:00"), next?.atZone(newYork)?.toLocalDateTime())
    }

    @Test
    fun aTimeRepeatedByDaylightSavingRingsOnlyOnce() {
        // 01:30 happens twice on Sunday 1 November 2026.
        val rule = rule(setOf(DayOfWeek.SUNDAY), "01:30")
        val before = LocalDateTime.parse("2026-11-01T00:00").atZone(newYork).toInstant()
        val first = requireNotNull(RecurrenceRules.nextOccurrence(rule, before, newYork))

        val following = RecurrenceRules.nextOccurrence(rule, first.plusSeconds(1), newYork)

        assertEquals(LocalDate.parse("2026-11-08"), following?.atZone(newYork)?.toLocalDate())
    }

    @Test
    fun noDaysMeansNoOccurrence() {
        val now = LocalDateTime.parse("2026-11-02T00:00").atZone(india).toInstant()

        assertNull(RecurrenceRules.nextOccurrence(rule(emptySet(), "08:00"), now, india))
    }

    private val weekdays = DayOfWeek.values().take(5).toSet()

    private fun rule(
        days: Set<DayOfWeek>,
        time: String,
    ) = RecurringCall(
        id = UUID.randomUUID().toString(),
        callerPresetId = UUID.randomUUID().toString(),
        days = days,
        time = LocalTime.parse(time),
    )

    private fun assertNext(
        expected: String,
        rule: RecurringCall,
        now: String,
    ) {
        val next = RecurrenceRules.nextOccurrence(rule, LocalDateTime.parse(now).atZone(india).toInstant(), india)
        assertEquals(LocalDateTime.parse(expected).atZone(india).toInstant(), next)
    }
}

package com.siddumoni.fakecall.routines

import com.siddumoni.fakecall.scheduling.ScheduleTimeResolver
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** A call that repeats on chosen weekdays at a wall-clock time in the phone's current time zone. */
data class RecurringCall(
    val id: String,
    val callerPresetId: String,
    val days: Set<DayOfWeek>,
    val time: LocalTime,
    /** When set, its caller, ring time, call length and reminder apply. */
    val scenarioId: String? = null,
    val enabled: Boolean = true,
    /** The latest date already rung, missed or skipped; it never rings twice for one date. */
    val lastHandledDate: LocalDate? = null,
    val lastMissedEpochMillis: Long? = null,
)

object RecurrenceRules {
    /** A handled date further ahead than this comes from a wrong clock and is ignored. */
    private const val MAX_SKIP_AHEAD_DAYS = 60L
    private const val SEARCH_DAYS = 14L

    /**
     * The first occurrence after [now]. A time that a daylight-saving change skips rings right
     * after the gap; a time that happens twice rings the first time only.
     */
    fun nextOccurrence(
        call: RecurringCall,
        now: Instant,
        zone: ZoneId,
    ): Instant? {
        if (call.days.isEmpty()) return null
        val today = now.atZone(zone).toLocalDate()
        val handled = call.lastHandledDate?.takeIf { !it.isAfter(today.plusDays(MAX_SKIP_AHEAD_DAYS)) }
        val start = if (handled != null && !handled.isBefore(today)) handled.plusDays(1) else today
        return (0L..SEARCH_DAYS)
            .asSequence()
            .map { start.plusDays(it) }
            .filter { it.dayOfWeek in call.days }
            .map { ScheduleTimeResolver.resolve(LocalDateTime.of(it, call.time), zone) }
            .firstOrNull { it.isAfter(now) }
    }
}

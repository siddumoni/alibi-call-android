package com.siddumoni.fakecall.routines

import com.siddumoni.fakecall.scheduling.ScheduledCall
import com.siddumoni.fakecall.scheduling.ScheduledCallCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

class RoutineCodecsTest {
    private val scenario =
        CallScenario(
            id = UUID.randomUUID().toString(),
            name = "Escape | dinner",
            callerPresetId = UUID.randomUUID().toString(),
            delaySeconds = 600,
            ringSeconds = 20,
            talkSeconds = 60,
            followUpMinutes = 10,
            followUpNote = "Text them back",
        )

    @Test
    fun scenarioSurvivesStorage() {
        assertEquals(scenario, RoutineCodecs.decodeScenario(RoutineCodecs.encode(scenario)))
    }

    @Test
    fun repeatingCallSurvivesStorageWithAndWithoutOptionalValues() {
        val plain =
            RecurringCall(
                id = UUID.randomUUID().toString(),
                callerPresetId = UUID.randomUUID().toString(),
                days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                time = LocalTime.of(17, 30),
            )
        val full =
            plain.copy(
                scenarioId = scenario.id,
                enabled = false,
                lastHandledDate = LocalDate.parse("2026-11-02"),
                lastMissedEpochMillis = 1_800_000_000_000L,
            )

        assertEquals(plain, RoutineCodecs.decodeRecurring(RoutineCodecs.encode(plain)))
        assertEquals(full, RoutineCodecs.decodeRecurring(RoutineCodecs.encode(full)))
    }

    @Test
    fun reminderSurvivesStorage() {
        val followUp = FollowUp(UUID.randomUUID().toString(), 1_800_000_000_000L, "Meeting", "")

        assertEquals(followUp, RoutineCodecs.decodeFollowUp(RoutineCodecs.encode(followUp)))
    }

    @Test
    fun unreadableRecordsAreIgnored() {
        assertNull(RoutineCodecs.decodeScenario("broken"))
        assertNull(RoutineCodecs.decodeRecurring("1|x|y|9|0||true||"))
        assertNull(RoutineCodecs.decodeFollowUp("2|a|1|b|c"))
    }

    @Test
    fun outOfRangeScenarioValuesAreRejected() {
        assertFalse(scenario.copy(name = " ").isValid)
        assertFalse(scenario.copy(delaySeconds = 0).isValid)
        assertFalse(scenario.copy(ringSeconds = 61).isValid)
        assertFalse(scenario.copy(talkSeconds = 2).isValid)
        assertFalse(scenario.copy(followUpMinutes = -1).isValid)
    }

    @Test
    fun ringTimeComesFromTheScenarioOrTheStandard() {
        assertEquals(20_000L, CallScenario.ringMillis(scenario))
        assertEquals(30_000L, CallScenario.ringMillis(null))
    }

    @Test
    fun scheduledCallKeepsItsScenarioAndRepeatingLinks() {
        val call =
            ScheduledCall(
                id = UUID.randomUUID().toString(),
                callerPresetId = UUID.randomUUID().toString(),
                triggerAtEpochMillis = 1_800_000_000_000L,
                recurrenceId = UUID.randomUUID().toString(),
            )

        assertEquals(call, ScheduledCallCodec.decode(ScheduledCallCodec.encode(call)))
        val both = call.copy(scenarioId = scenario.id)
        assertEquals(both, ScheduledCallCodec.decode(ScheduledCallCodec.encode(both)))
    }
}

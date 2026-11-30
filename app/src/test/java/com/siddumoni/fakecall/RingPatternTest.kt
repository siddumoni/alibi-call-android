package com.siddumoni.fakecall

import com.siddumoni.fakecall.notifications.RingVibrator
import com.siddumoni.fakecall.scheduling.ScheduledCallAlarmScheduler
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class RingPatternTest {
    @Test
    fun aCallRingsForThirtySeconds() {
        assertEquals(30_000L, ScheduledCallAlarmScheduler.RING_TIMEOUT_MILLIS)
    }

    @Test
    fun vibrationCoversTheWholeRingAndThenEnds() {
        val timings = RingVibrator.timings(ScheduledCallAlarmScheduler.RING_TIMEOUT_MILLIS)

        assertEquals(30_000L, timings.sum())
        // Starts at once, then alternates pulses and pauses with no long gap.
        assertArrayEquals(longArrayOf(0L, 1_000L, 800L, 1_000L), timings.copyOf(4))
        assertEquals(1_000L, timings.max())
    }

    @Test
    fun noTimeLeftMeansNoVibration() {
        assertEquals(0L, RingVibrator.timings(-5L).sum())
    }
}

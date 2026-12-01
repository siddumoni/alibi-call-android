package com.siddumoni.fakecall

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.siddumoni.fakecall.data.preferences.ScheduledCallRepository
import com.siddumoni.fakecall.notifications.RingVibrator
import com.siddumoni.fakecall.scheduling.ScheduledCall
import com.siddumoni.fakecall.scheduling.ScheduledCallAction
import com.siddumoni.fakecall.scheduling.ScheduledCallDeliveryMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RingVibratorTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val schedules = ScheduledCallRepository(context)
    private val call =
        ScheduledCall(
            id = UUID.randomUUID().toString(),
            callerPresetId = UUID.randomUUID().toString(),
            triggerAtEpochMillis = System.currentTimeMillis() + RING_MILLIS,
            deliveryMode = ScheduledCallDeliveryMode.EXACT,
        )

    @After
    fun tearDown() {
        RingVibrator.stop(context, call.id)
        runBlocking { schedules.remove(call.id) }
    }

    @Test
    fun stopsWhenTheCallStopsRingingWithoutAnExplicitStop() =
        runBlocking {
            ring()
            RingVibrator.start(context, call.id, RING_MILLIS)
            delay(SETTLE_MILLIS)
            assertEquals(call.id, RingVibrator.ringingCallId())

            schedules.transition(call.id, ScheduledCallAction.DECLINE)

            awaitStopped()
        }

    @Test
    fun doesNotKeepVibratingForACallThatEndedBeforeItStarted() =
        runBlocking {
            ring()
            schedules.transition(call.id, ScheduledCallAction.DECLINE)

            RingVibrator.start(context, call.id, RING_MILLIS)

            awaitStopped()
        }

    private suspend fun ring() {
        schedules.upsert(call)
        assertTrue(schedules.transition(call.id, ScheduledCallAction.ALARM_FIRED))
    }

    private suspend fun awaitStopped() {
        withTimeout(TIMEOUT_MILLIS) {
            while (RingVibrator.ringingCallId() != null) delay(POLL_MILLIS)
        }
    }

    private companion object {
        const val RING_MILLIS = 30_000L
        const val SETTLE_MILLIS = 500L
        const val TIMEOUT_MILLIS = 5_000L
        const val POLL_MILLIS = 50L
    }
}

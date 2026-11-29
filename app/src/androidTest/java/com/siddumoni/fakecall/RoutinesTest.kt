package com.siddumoni.fakecall

import android.Manifest
import android.app.NotificationManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.siddumoni.fakecall.data.preferences.CallerPresetRepository
import com.siddumoni.fakecall.data.preferences.RoutineRepository
import com.siddumoni.fakecall.data.preferences.ScheduledCallRepository
import com.siddumoni.fakecall.notifications.CallCompletion
import com.siddumoni.fakecall.notifications.FollowUpReminders
import com.siddumoni.fakecall.notifications.ScheduledCallDelivery
import com.siddumoni.fakecall.notifications.ScheduledCallNotifications
import com.siddumoni.fakecall.routines.CallScenario
import com.siddumoni.fakecall.routines.RecurringCall
import com.siddumoni.fakecall.scheduling.RecurrenceCoordinator
import com.siddumoni.fakecall.scheduling.ScheduleAlarmOperations
import com.siddumoni.fakecall.scheduling.ScheduleAlarmResult
import com.siddumoni.fakecall.scheduling.ScheduleReconciler
import com.siddumoni.fakecall.scheduling.ScheduledCall
import com.siddumoni.fakecall.scheduling.ScheduledCallAction
import com.siddumoni.fakecall.scheduling.ScheduledCallAlarmScheduler
import com.siddumoni.fakecall.scheduling.ScheduledCallState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoutinesTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val schedules = ScheduledCallRepository(context)
    private val routines = RoutineRepository(context)
    private val presets = CallerPresetRepository(context)
    private val alarms = FakeAlarms()
    private val callerId = UUID.randomUUID().toString()
    private val ruleId = UUID.randomUUID().toString()
    private val scenarioId = UUID.randomUUID().toString()

    @Before
    fun setUp() {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        runBlocking {
            clear()
            presets.save(callerId, "Fictional Caller", "")
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            clear()
            presets.delete(callerId)
        }
    }

    @Test
    fun repeatingCallKeepsExactlyOnePendingOccurrence() =
        runBlocking {
            routines.saveRecurring(everyDay())
            val coordinator = RecurrenceCoordinator(context, alarms)

            coordinator.sync()
            val first = pending().single()
            coordinator.sync()

            assertEquals(first, pending().single())
            assertEquals(ruleId, first.recurrenceId)
        }

    @Test
    fun editingReplacesAndPausingOrDeletingRemovesTheOccurrence() =
        runBlocking {
            val coordinator = RecurrenceCoordinator(context, alarms)
            routines.saveRecurring(everyDay())
            coordinator.sync()
            val first = pending().single()

            routines.saveRecurring(everyDay().copy(time = LocalTime.of(6, 15)))
            coordinator.sync()
            val edited = pending().single()
            assertTrue(edited.id != first.id)
            assertTrue(first.id in alarms.cancelled)

            routines.saveRecurring(everyDay().copy(enabled = false))
            coordinator.sync()
            assertTrue(pending().isEmpty())

            routines.saveRecurring(everyDay())
            coordinator.sync()
            routines.deleteRecurring(ruleId)
            coordinator.sync()
            assertTrue(pending().isEmpty())
        }

    @Test
    fun timeZoneChangeMovesTheOccurrenceToTheNewLocalTime() =
        runBlocking {
            routines.saveRecurring(everyDay())
            RecurrenceCoordinator(context, alarms, zone = { ZoneId.of("Asia/Kolkata") }).sync()

            RecurrenceCoordinator(context, alarms, zone = { ZoneId.of("Europe/London") }).sync()

            val local = Instant.ofEpochMilli(pending().single().triggerAtEpochMillis).atZone(ZoneId.of("Europe/London"))
            assertEquals(LocalTime.of(17, 30), local.toLocalTime())
        }

    @Test
    fun skipNextMovesToTheFollowingOccurrence() =
        runBlocking {
            routines.saveRecurring(everyDay())
            val coordinator = RecurrenceCoordinator(context)
            coordinator.sync(scheduleAlarms = false)
            val first = pending().single()

            coordinator.skipNext(ruleId)

            val next = pending().single()
            assertTrue(next.triggerAtEpochMillis > first.triggerAtEpochMillis)
            ScheduledCallAlarmScheduler(context).cancel(next.id)
        }

    @Test
    fun missedOccurrenceIsRecordedAndTheNextOneLinedUp() =
        runBlocking {
            routines.saveRecurring(everyDay())
            RecurrenceCoordinator(context, alarms).sync()
            val first = pending().single()
            val muchLater = first.triggerAtEpochMillis + 60 * 60_000L

            ScheduleReconciler(context, alarms, nowEpochMillis = { muchLater })
                .reconcile(notificationsAllowed = true, afterReboot = true)

            val rule = routines.recurring.first().single { it.id == ruleId }
            assertEquals(first.triggerAtEpochMillis, rule.lastMissedEpochMillis)
            assertTrue(pending().single().triggerAtEpochMillis > muchLater)
        }

    @Test
    fun scenarioSetsTheRingTimeAndLeavesAReminder() =
        runBlocking {
            routines.saveScenario(
                CallScenario(
                    id = scenarioId,
                    name = "Meeting",
                    callerPresetId = callerId,
                    ringSeconds = 20,
                    followUpMinutes = 30,
                ),
            )
            val triggerAt = System.currentTimeMillis() + 1_000L
            val call = ScheduledCall(UUID.randomUUID().toString(), callerId, triggerAt, scenarioId = scenarioId)
            schedules.upsert(call)
            while (System.currentTimeMillis() <= triggerAt) delay(100L)

            ScheduledCallDelivery.deliver(context, call.id)

            val manager = context.getSystemService(NotificationManager::class.java)
            val posted = manager.activeNotifications.firstOrNull { it.id == call.id.hashCode() }
            assertNotNull(posted)
            assertEquals(20_000L, posted?.notification?.timeoutAfter)

            assertTrue(CallCompletion.finish(context, call.id, ScheduledCallAction.DECLINE))
            assertNotNull(routines.followUps.first().firstOrNull { it.id == call.id })

            FollowUpReminders.show(context, call.id)
            assertNull(routines.followUps.first().firstOrNull { it.id == call.id })

            manager.cancel(call.id, 1)
            ScheduledCallAlarmScheduler(context).cancel(call.id)
            ScheduledCallNotifications.cancel(context, call.id)
        }

    private fun everyDay() =
        RecurringCall(
            id = ruleId,
            callerPresetId = callerId,
            days = DayOfWeek.values().toSet(),
            time = LocalTime.of(17, 30),
        )

    private suspend fun pending() = schedules.calls.first().filter { it.recurrenceId == ruleId && it.state == ScheduledCallState.SCHEDULED }

    private suspend fun clear() {
        routines.deleteRecurring(ruleId)
        routines.deleteScenario(scenarioId)
        schedules.calls.first().forEach {
            ScheduledCallAlarmScheduler(context).cancel(it.id)
            schedules.remove(it.id)
        }
    }

    private class FakeAlarms : ScheduleAlarmOperations {
        val cancelled = mutableListOf<String>()

        override fun schedule(call: ScheduledCall) = ScheduleAlarmResult.SCHEDULED

        override fun cancel(scheduleId: String) {
            cancelled += scheduleId
        }
    }
}

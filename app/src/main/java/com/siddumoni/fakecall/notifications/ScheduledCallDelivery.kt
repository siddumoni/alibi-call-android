package com.siddumoni.fakecall.notifications

import android.content.Context
import android.util.Log
import com.siddumoni.fakecall.data.preferences.CallSettingsRepository
import com.siddumoni.fakecall.data.preferences.CallerPresetRepository
import com.siddumoni.fakecall.data.preferences.RoutineRepository
import com.siddumoni.fakecall.data.preferences.ScheduledCallRepository
import com.siddumoni.fakecall.routines.CallScenario
import com.siddumoni.fakecall.scheduling.RecurrenceCoordinator
import com.siddumoni.fakecall.scheduling.ScheduledCall
import com.siddumoni.fakecall.scheduling.ScheduledCallAction
import com.siddumoni.fakecall.scheduling.ScheduledCallAlarmScheduler
import com.siddumoni.fakecall.scheduling.ScheduledCallState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Starts ringing a due schedule. Safe to call more than once for the same schedule. */
object ScheduledCallDelivery {
    suspend fun deliver(
        context: Context,
        id: String,
    ) {
        val appContext = context.applicationContext
        val schedules = ScheduledCallRepository(appContext)
        val scheduler = ScheduledCallAlarmScheduler(appContext)
        val call =
            schedules.calls
                .first()
                .firstOrNull { it.id == id }
                ?: return
        if (call.state != ScheduledCallState.SCHEDULED) return

        if (call.triggerAtEpochMillis > System.currentTimeMillis()) {
            try {
                // Permission revocation must not silently change an exact schedule. Leave
                // the record pending; foreground reconciliation can restore it after access.
                scheduler.schedule(call)
            } catch (_: Exception) {
                schedules.transition(id, ScheduledCallAction.TIMEOUT)
                scheduler.cancelTrigger(id)
                ScheduledCallNotifications.cancel(appContext, id)
            }
            return
        }

        val caller =
            CallerPresetRepository(appContext)
                .presets
                .first()
                .firstOrNull { it.id == call.callerPresetId }
        if (caller == null || !ScheduledCallNotifications.canPost(appContext)) {
            if (schedules.transition(id, ScheduledCallAction.TIMEOUT)) advance(appContext, call, missed = true)
            return
        }
        val fullScreen =
            CallSettingsRepository(appContext)
                .settings
                .first()
                .fullScreen

        if (!schedules.transition(id, ScheduledCallAction.ALARM_FIRED)) return
        scheduler.cancelTrigger(id)
        val ringingCall = call.copy(state = ScheduledCallState.RINGING)
        val ringMillis = CallScenario.ringMillis(RoutineRepository(appContext).scenario(call.scenarioId))
        if (!ScheduledCallNotifications.show(appContext, ringingCall, caller, fullScreen, ringMillis)) {
            schedules.transition(id, ScheduledCallAction.TIMEOUT)
            advance(appContext, call, missed = true)
            return
        }
        RingVibrator.start(appContext, id, ringMillis)
        try {
            scheduler.scheduleTimeout(id, System.currentTimeMillis() + ringMillis)
        } catch (_: Exception) {
            // The notification has its own platform timeout, but without this alarm
            // persisted state could remain RINGING forever. Fail closed and clean up.
            schedules.transition(id, ScheduledCallAction.TIMEOUT)
            ScheduledCallNotifications.cancel(appContext, id)
            advance(appContext, call, missed = true)
            return
        }
        advance(appContext, call, missed = false)
        // The phone's own alert for the new notification can interrupt the vibration that was just
        // started, so start the remainder again once that has played. No effect if already stopped.
        delay(SYSTEM_ALERT_SETTLE_MILLIS)
        RingVibrator.resume(appContext, id)
    }

    /** A repeating call lines up its next occurrence. A failure here must not stop the ring. */
    private suspend fun advance(
        context: Context,
        call: ScheduledCall,
        missed: Boolean,
    ) {
        if (call.recurrenceId == null) return
        try {
            RecurrenceCoordinator(context).advance(call, missed)
        } catch (exception: Exception) {
            if (exception is CancellationException) throw exception
            // Opening the app or restarting the phone lines it up again.
            Log.w("ScheduledCallDelivery", "Next occurrence could not be set")
        }
    }

    private const val SYSTEM_ALERT_SETTLE_MILLIS = 1_500L
}

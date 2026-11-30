package com.siddumoni.fakecall.trigger

import android.content.Context
import com.siddumoni.fakecall.call.CallSession
import com.siddumoni.fakecall.data.preferences.CallSettingsRepository
import com.siddumoni.fakecall.data.preferences.CallerPresetRepository
import com.siddumoni.fakecall.data.preferences.ScheduledCallRepository
import com.siddumoni.fakecall.notifications.ScheduledCallNotifications
import com.siddumoni.fakecall.notifications.ShortDelayDelivery
import com.siddumoni.fakecall.scheduling.ScheduleAlarmResult
import com.siddumoni.fakecall.scheduling.ScheduledCall
import com.siddumoni.fakecall.scheduling.ScheduledCallAction
import com.siddumoni.fakecall.scheduling.ScheduledCallAlarmScheduler
import com.siddumoni.fakecall.scheduling.ScheduledCallDeliveryMode
import com.siddumoni.fakecall.scheduling.ScheduledCallState
import com.siddumoni.fakecall.settings.CallSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

sealed interface QuickCallOutcome {
    data class Scheduled(
        val call: ScheduledCall,
    ) : QuickCallOutcome

    /** A call is already waiting, ringing or in progress. */
    data object Busy : QuickCallOutcome

    data object NoCaller : QuickCallOutcome

    data object NotificationsBlocked : QuickCallOutcome

    /** Without Alarms & reminders access a call could ring long after it was wanted. */
    data object ExactAlarmsBlocked : QuickCallOutcome

    data object Failed : QuickCallOutcome
}

/** Schedules a quick call from the app, the Quick Settings tile, the widget or an app shortcut. */
class QuickCallTrigger(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val schedules = ScheduledCallRepository(appContext)
    private val scheduler = ScheduledCallAlarmScheduler(appContext)

    /** [delaySeconds] overrides the saved delay. */
    suspend fun create(delaySeconds: Int? = null): QuickCallOutcome = mutex.withLock { createLocked(delaySeconds) }

    private suspend fun createLocked(delaySeconds: Int?): QuickCallOutcome {
        val preferences = CallSettingsRepository(appContext)
        val settings = preferences.settings.first()
        val callers = CallerPresetRepository(appContext).presets.first()
        val caller =
            callers.firstOrNull { it.id == settings.triggerCallerId }
                ?: callers.firstOrNull()
                ?: return QuickCallOutcome.NoCaller
        if (!ScheduledCallNotifications.canPost(appContext)) return QuickCallOutcome.NotificationsBlocked
        if (!scheduler.canScheduleExactAlarms()) return QuickCallOutcome.ExactAlarmsBlocked

        val pendingId = preferences.quickCallId.first()
        val now = System.currentTimeMillis()
        for (existing in schedules.calls.first()) {
            when {
                existing.id == pendingId &&
                    existing.state == ScheduledCallState.SCHEDULED &&
                    existing.triggerAtEpochMillis > now -> return QuickCallOutcome.Busy
                existing.state == ScheduledCallState.RINGING -> return QuickCallOutcome.Busy
                existing.state == ScheduledCallState.IN_CALL -> {
                    if (CallSession.activeCallId == existing.id) return QuickCallOutcome.Busy
                    // Left over from a call screen that no longer exists.
                    schedules.transition(existing.id, ScheduledCallAction.END)
                }
            }
        }

        val delaySecondsToUse = CallSettings.clampDelay(delaySeconds ?: settings.triggerDelaySeconds)
        val call =
            ScheduledCall(
                id = UUID.randomUUID().toString(),
                callerPresetId = caller.id,
                triggerAtEpochMillis = System.currentTimeMillis() + delaySecondsToUse * 1_000L,
                deliveryMode = ScheduledCallDeliveryMode.EXACT,
            )
        schedules.upsert(call)
        if (scheduler.schedule(call) != ScheduleAlarmResult.SCHEDULED) {
            schedules.remove(call.id)
            return QuickCallOutcome.Failed
        }
        preferences.setQuickCallId(call.id)
        ShortDelayDelivery.deliverSoonIfNeeded(appContext, call)
        return QuickCallOutcome.Scheduled(call)
    }

    private companion object {
        /** Two taps in quick succession must not create two calls. */
        val mutex = Mutex()
    }
}

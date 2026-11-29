package com.siddumoni.fakecall.scheduling

import android.content.Context
import com.siddumoni.fakecall.data.preferences.ScheduledCallRepository
import com.siddumoni.fakecall.notifications.ScheduledCallNotifications
import kotlinx.coroutines.flow.first

enum class ReconcileResult {
    COMPLETE,
    NOTIFICATION_PERMISSION_REQUIRED,
    EXACT_ALARM_PERMISSION_REQUIRED,
}

/** Small boundary that allows schedule reconciliation to be tested without real OS alarms. */
interface ScheduleAlarmOperations {
    fun schedule(call: ScheduledCall): ScheduleAlarmResult

    fun cancel(scheduleId: String)
}

/** Brings AlarmManager and notifications in line with the persisted schedule records. */
class ScheduleReconciler(
    context: Context,
    private val scheduler: ScheduleAlarmOperations = ScheduledCallAlarmScheduler(context.applicationContext),
    private val nowEpochMillis: () -> Long = System::currentTimeMillis,
) {
    private val appContext = context.applicationContext
    private val repository = ScheduledCallRepository(appContext)
    private val recurrences = RecurrenceCoordinator(appContext, scheduler, nowEpochMillis)

    suspend fun reconcile(
        notificationsAllowed: Boolean,
        afterReboot: Boolean = false,
    ): ReconcileResult {
        var result = ReconcileResult.COMPLETE
        repository.calls.first().forEach { call ->
            val now = nowEpochMillis()
            val closingAction =
                if (afterReboot) {
                    ScheduleRecoveryPolicy.rebootActionFor(call, now)
                } else {
                    ScheduleRecoveryPolicy.expiryActionFor(call, now)
                }
            if (closingAction != null) {
                // A waiting call that is now overdue never rang: it is missed, not rung late.
                if (repository.transition(call.id, closingAction) && call.state == ScheduledCallState.SCHEDULED) {
                    recurrences.markHandled(call, missed = true)
                }
                scheduler.cancel(call.id)
                ScheduledCallNotifications.cancel(appContext, call.id)
                return@forEach
            }
            if (call.state != ScheduledCallState.SCHEDULED) return@forEach
            if (!notificationsAllowed) {
                scheduler.cancel(call.id)
                result = ReconcileResult.NOTIFICATION_PERMISSION_REQUIRED
                return@forEach
            }
            // Re-arm overdue RTC alarms still inside their grace window after a clock change.
            // Keep the persisted absolute trigger instant unchanged.
            val alarmNow = nowEpochMillis()
            val alarmCall =
                call.copy(
                    triggerAtEpochMillis =
                        ScheduleRecoveryPolicy.alarmTriggerAt(
                            call,
                            alarmNow,
                        ),
                )
            if (scheduler.schedule(alarmCall) == ScheduleAlarmResult.EXACT_ALARM_PERMISSION_REQUIRED) {
                result = ReconcileResult.EXACT_ALARM_PERMISSION_REQUIRED
            }
        }
        val repeats = recurrences.sync(scheduleAlarms = notificationsAllowed)
        if (repeats == ScheduleAlarmResult.EXACT_ALARM_PERMISSION_REQUIRED && result == ReconcileResult.COMPLETE) {
            result = ReconcileResult.EXACT_ALARM_PERMISSION_REQUIRED
        }
        return result
    }
}

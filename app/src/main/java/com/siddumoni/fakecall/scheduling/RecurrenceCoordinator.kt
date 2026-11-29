package com.siddumoni.fakecall.scheduling

import android.content.Context
import com.siddumoni.fakecall.data.preferences.RoutineRepository
import com.siddumoni.fakecall.data.preferences.ScheduledCallRepository
import com.siddumoni.fakecall.routines.RecurrenceRules
import com.siddumoni.fakecall.routines.RecurringCall
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

/**
 * Keeps exactly one pending call for every enabled repeating call. Safe to run at any time: after
 * an edit, a ring, a restart, a clock change or a time-zone change.
 */
class RecurrenceCoordinator(
    context: Context,
    private val scheduler: ScheduleAlarmOperations = ScheduledCallAlarmScheduler(context.applicationContext),
    private val nowEpochMillis: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    private val appContext = context.applicationContext
    private val schedules = ScheduledCallRepository(appContext)
    private val routines = RoutineRepository(appContext)

    /** Records that [call] rang or was missed, then lines up the following occurrence. */
    suspend fun advance(
        call: ScheduledCall,
        missed: Boolean,
        scheduleAlarms: Boolean = true,
    ) {
        markHandled(call, missed)
        sync(scheduleAlarms)
    }

    suspend fun markHandled(
        call: ScheduledCall,
        missed: Boolean,
    ) {
        val ruleId = call.recurrenceId ?: return
        routines.markHandled(
            id = ruleId,
            date = Instant.ofEpochMilli(call.triggerAtEpochMillis).atZone(zone()).toLocalDate(),
            missedAtEpochMillis = call.triggerAtEpochMillis.takeIf { missed },
        )
    }

    /** Skips the waiting occurrence; the one after it stays. */
    suspend fun skipNext(ruleId: String) {
        val pending =
            schedules.calls
                .first()
                .firstOrNull { it.recurrenceId == ruleId && it.state == ScheduledCallState.SCHEDULED }
                ?: return
        markHandled(pending, missed = false)
        mutex.withLock { discard(pending) }
        sync()
    }

    suspend fun sync(scheduleAlarms: Boolean = true): ScheduleAlarmResult =
        mutex.withLock {
            val rules = routines.recurring.first().associateBy { it.id }
            val instances = schedules.calls.first().filter { it.recurrenceId != null }
            instances.forEach { call ->
                if (call.state in FINISHED_STATES) {
                    schedules.remove(call.id)
                } else if (call.recurrenceId !in rules) {
                    discard(call)
                }
            }
            var result = ScheduleAlarmResult.SCHEDULED
            rules.values.forEach { rule ->
                val pending =
                    instances.filter { it.recurrenceId == rule.id && it.state == ScheduledCallState.SCHEDULED }
                if (arrange(rule, pending, scheduleAlarms) == ScheduleAlarmResult.EXACT_ALARM_PERMISSION_REQUIRED) {
                    result = ScheduleAlarmResult.EXACT_ALARM_PERMISSION_REQUIRED
                }
            }
            result
        }

    private suspend fun arrange(
        rule: RecurringCall,
        pending: List<ScheduledCall>,
        scheduleAlarms: Boolean,
    ): ScheduleAlarmResult {
        if (!rule.enabled) {
            pending.forEach { discard(it) }
            return ScheduleAlarmResult.SCHEDULED
        }
        val now = nowEpochMillis()
        // One that is due right now belongs to delivery.
        if (pending.any { it.triggerAtEpochMillis <= now }) return ScheduleAlarmResult.SCHEDULED
        val next =
            RecurrenceRules
                .nextOccurrence(rule, Instant.ofEpochMilli(now), zone())
                ?.toEpochMilli()
                ?: return ScheduleAlarmResult.SCHEDULED
        val callerId = routines.scenario(rule.scenarioId)?.callerPresetId ?: rule.callerPresetId
        val current =
            pending.firstOrNull {
                it.triggerAtEpochMillis == next && it.callerPresetId == callerId && it.scenarioId == rule.scenarioId
            }
        pending.filter { it.id != current?.id }.forEach { discard(it) }
        val call =
            current ?: ScheduledCall(
                id = UUID.randomUUID().toString(),
                callerPresetId = callerId,
                triggerAtEpochMillis = next,
                deliveryMode = ScheduledCallDeliveryMode.EXACT,
                scenarioId = rule.scenarioId,
                recurrenceId = rule.id,
            ).also { schedules.upsert(it) }
        return if (scheduleAlarms) scheduler.schedule(call) else ScheduleAlarmResult.SCHEDULED
    }

    /** Removes a waiting call unless it has started ringing in the meantime. */
    private suspend fun discard(call: ScheduledCall) {
        if (call.state == ScheduledCallState.SCHEDULED &&
            !schedules.transition(call.id, ScheduledCallAction.CANCEL)
        ) {
            return
        }
        if (call.state == ScheduledCallState.RINGING || call.state == ScheduledCallState.IN_CALL) return
        scheduler.cancel(call.id)
        schedules.remove(call.id)
    }

    private companion object {
        val FINISHED_STATES =
            setOf(ScheduledCallState.ENDED, ScheduledCallState.CANCELLED, ScheduledCallState.TIMED_OUT)

        /** Delivery, the app screen and system broadcasts may all ask at once. */
        val mutex = Mutex()
    }
}

package com.siddumoni.fakecall.routines

import android.content.Context
import com.siddumoni.fakecall.data.preferences.ScheduledCallRepository
import com.siddumoni.fakecall.notifications.ScheduledCallNotifications
import com.siddumoni.fakecall.notifications.ShortDelayDelivery
import com.siddumoni.fakecall.scheduling.ScheduleAlarmResult
import com.siddumoni.fakecall.scheduling.ScheduledCall
import com.siddumoni.fakecall.scheduling.ScheduledCallAlarmScheduler
import com.siddumoni.fakecall.scheduling.ScheduledCallDeliveryMode
import java.util.UUID

enum class ScenarioStartResult {
    STARTED,
    NOTIFICATIONS_BLOCKED,
    EXACT_ALARMS_BLOCKED,
    FAILED,
}

/** Schedules a scenario's call after its delay. */
class ScenarioStarter(
    context: Context,
) {
    private val appContext = context.applicationContext

    suspend fun start(scenario: CallScenario): ScenarioStartResult {
        if (!ScheduledCallNotifications.canPost(appContext)) return ScenarioStartResult.NOTIFICATIONS_BLOCKED
        val scheduler = ScheduledCallAlarmScheduler(appContext)
        if (!scheduler.canScheduleExactAlarms()) return ScenarioStartResult.EXACT_ALARMS_BLOCKED
        val schedules = ScheduledCallRepository(appContext)
        val call =
            ScheduledCall(
                id = UUID.randomUUID().toString(),
                callerPresetId = scenario.callerPresetId,
                triggerAtEpochMillis = System.currentTimeMillis() + scenario.delaySeconds * 1_000L,
                deliveryMode = ScheduledCallDeliveryMode.EXACT,
                scenarioId = scenario.id,
            )
        schedules.upsert(call)
        if (scheduler.schedule(call) != ScheduleAlarmResult.SCHEDULED) {
            schedules.remove(call.id)
            return ScenarioStartResult.FAILED
        }
        ShortDelayDelivery.deliverSoonIfNeeded(appContext, call)
        return ScenarioStartResult.STARTED
    }
}

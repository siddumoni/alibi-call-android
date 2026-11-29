package com.siddumoni.fakecall.notifications

import android.content.Context
import com.siddumoni.fakecall.data.preferences.ScheduledCallRepository
import com.siddumoni.fakecall.scheduling.ScheduledCallAction
import com.siddumoni.fakecall.scheduling.ScheduledCallState
import kotlinx.coroutines.flow.first

/** Applies the action that ends a call, then sets up its scenario's reminder if it has one. */
object CallCompletion {
    suspend fun finish(
        context: Context,
        id: String,
        action: ScheduledCallAction,
    ): Boolean {
        val schedules = ScheduledCallRepository(context)
        val before = schedules.calls.first().firstOrNull { it.id == id }
        if (!schedules.transition(id, action)) return false
        if (before != null &&
            (before.state == ScheduledCallState.RINGING || before.state == ScheduledCallState.IN_CALL) &&
            action != ScheduledCallAction.ANSWER
        ) {
            FollowUpReminders.afterCall(context, before)
        }
        return true
    }
}

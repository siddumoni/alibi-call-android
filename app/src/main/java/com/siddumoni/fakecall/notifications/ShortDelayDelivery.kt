package com.siddumoni.fakecall.notifications

import android.content.Context
import com.siddumoni.fakecall.scheduling.ScheduledCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Android postpones alarms set less than five seconds ahead, so a shorter delay is timed here. The
 * alarm stays registered in case the app is stopped first; delivery happens only once.
 */
object ShortDelayDelivery {
    private const val SYSTEM_MINIMUM_ALARM_MILLIS = 5_000L
    private const val CLOCK_MARGIN_MILLIS = 20L

    /** Outlives the screen, tile or widget that asked for the call. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun deliverSoonIfNeeded(
        context: Context,
        call: ScheduledCall,
    ) {
        val wait = call.triggerAtEpochMillis - System.currentTimeMillis()
        if (wait >= SYSTEM_MINIMUM_ALARM_MILLIS) return
        val appContext = context.applicationContext
        scope.launch {
            delay(wait.coerceAtLeast(0L) + CLOCK_MARGIN_MILLIS)
            ScheduledCallDelivery.deliver(appContext, call.id)
        }
    }
}

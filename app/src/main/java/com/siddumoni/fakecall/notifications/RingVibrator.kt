package com.siddumoni.fakecall.notifications

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import com.siddumoni.fakecall.data.preferences.ScheduledCallRepository
import com.siddumoni.fakecall.scheduling.ScheduledCallState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Vibrates for as long as a call rings. Some phones play a notification's vibration only once, so
 * the app plays its own pattern. The pattern is finite: it ends with the ring even if the app is
 * stopped before it can cancel it.
 */
object RingVibrator {
    private const val PULSE_MILLIS = 1_000L
    private const val PAUSE_MILLIS = 800L

    private var ringingId: String? = null
    private var deadlineElapsedMillis = 0L
    private var watch: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The call being vibrated for, or null once stopped. */
    @Synchronized
    fun ringingCallId(): String? = ringingId

    /** Alternating pause and pulse lengths that add up to exactly [durationMillis]. */
    fun timings(durationMillis: Long): LongArray {
        val timings = mutableListOf(0L)
        var remaining = durationMillis.coerceAtLeast(0L)
        var pulse = true
        while (remaining > 0L) {
            val step = minOf(remaining, if (pulse) PULSE_MILLIS else PAUSE_MILLIS)
            timings += step
            remaining -= step
            pulse = !pulse
        }
        return timings.toLongArray()
    }

    @Synchronized
    fun start(
        context: Context,
        scheduleId: String,
        durationMillis: Long,
    ) {
        ringingId = scheduleId
        deadlineElapsedMillis = SystemClock.elapsedRealtime() + durationMillis
        play(context)
        watch?.cancel()
        watch = stopWhenNoLongerRinging(context.applicationContext, scheduleId)
    }

    /**
     * Stops as soon as the saved call leaves the ringing state, even if it ended before the
     * vibration started or while the caller of [stop] was interrupted.
     */
    private fun stopWhenNoLongerRinging(
        context: Context,
        scheduleId: String,
    ): Job =
        scope.launch {
            try {
                ScheduledCallRepository(context).calls.first { calls ->
                    calls.none { it.id == scheduleId && it.state == ScheduledCallState.RINGING }
                }
                stop(context, scheduleId)
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                // Unreadable storage: the finite pattern still ends with the ring.
            }
        }

    /** Restarts the rest of the pattern if a system effect interrupted it. Does nothing once stopped. */
    @Synchronized
    fun resume(
        context: Context,
        scheduleId: String,
    ) {
        if (ringingId == scheduleId) play(context)
    }

    @Synchronized
    fun stop(
        context: Context,
        scheduleId: String,
    ) {
        if (ringingId != scheduleId) return
        ringingId = null
        watch?.cancel()
        watch = null
        vibrator(context).cancel()
    }

    private fun play(context: Context) {
        val remaining = deadlineElapsedMillis - SystemClock.elapsedRealtime()
        if (remaining <= 0L || !allowed(context)) return
        val vibrator = vibrator(context)
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(
            VibrationEffect.createWaveform(timings(remaining), -1),
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_RINGTONE),
        )
    }

    /** Silent mode, Do Not Disturb and a notification category the user quietened all win. */
    private fun allowed(context: Context): Boolean {
        if (context.getSystemService(AudioManager::class.java).ringerMode == AudioManager.RINGER_MODE_SILENT) {
            return false
        }
        val notifications = context.getSystemService(NotificationManager::class.java)
        if (notifications.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL) return false
        val channel = notifications.getNotificationChannel(ScheduledCallNotifications.CHANNEL_ID)
        return channel == null || channel.importance >= NotificationManager.IMPORTANCE_DEFAULT
    }

    /**
     * Always from the application context: Android only cancels a vibration through the same
     * vibrator service instance that started it, and each Activity has its own.
     */
    private fun vibrator(context: Context) = context.applicationContext.getSystemService(VibratorManager::class.java).defaultVibrator
}

package com.siddumoni.fakecall.notifications

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager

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

    private fun vibrator(context: Context) = context.getSystemService(VibratorManager::class.java).defaultVibrator
}

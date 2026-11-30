package com.siddumoni.fakecall.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.siddumoni.fakecall.MainActivity
import com.siddumoni.fakecall.R
import com.siddumoni.fakecall.data.preferences.RoutineRepository
import com.siddumoni.fakecall.routines.FollowUp
import com.siddumoni.fakecall.scheduling.ScheduledCall
import com.siddumoni.fakecall.scheduling.ScheduledCallAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The optional reminder a scenario shows a while after its call. */
object FollowUpReminders {
    const val CHANNEL_ID = "call_reminders"
    private const val ACTION_REMIND = "com.siddumoni.fakecall.action.FOLLOW_UP"
    private const val EXTRA_ID = "com.siddumoni.fakecall.extra.FOLLOW_UP_ID"

    /** A reminder that came due while the phone was off is still shown for this long. */
    private const val LATE_LIMIT_MILLIS = 24L * 60L * 60L * 1000L

    suspend fun afterCall(
        context: Context,
        call: ScheduledCall,
    ) {
        val routines = RoutineRepository(context)
        val scenario = routines.scenario(call.scenarioId) ?: return
        if (scenario.followUpMinutes <= 0) return
        val followUp =
            FollowUp(
                id = call.id,
                dueEpochMillis = System.currentTimeMillis() + scenario.followUpMinutes * 60_000L,
                title = scenario.name,
                note = scenario.followUpNote,
            )
        routines.saveFollowUp(followUp)
        arm(context, followUp)
    }

    /** Alarms are lost on restart: sets them again, and shows or drops overdue reminders. */
    suspend fun restore(context: Context) {
        val now = System.currentTimeMillis()
        RoutineRepository(context).followUps.first().forEach { followUp ->
            when {
                followUp.dueEpochMillis > now -> arm(context, followUp)
                now - followUp.dueEpochMillis <= LATE_LIMIT_MILLIS -> show(context, followUp.id)
                else -> RoutineRepository(context).takeFollowUp(followUp.id)
            }
        }
    }

    suspend fun show(
        context: Context,
        id: String,
    ) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val followUp = RoutineRepository(context).takeFollowUp(id) ?: return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.follow_up_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val open =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(followUp.title)
                .setContentText(followUp.note.ifBlank { context.getString(R.string.follow_up_default_note) })
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        try {
            NotificationManagerCompat.from(context).notify(followUp.id, 1, notification)
        } catch (_: SecurityException) {
            // Notification access was withdrawn just now; there is nothing else to show it with.
        }
    }

    private fun arm(
        context: Context,
        followUp: FollowUp,
    ) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent =
            Intent(context, FollowUpReceiver::class.java).apply {
                action = ACTION_REMIND
                data = Uri.parse("alibicall://follow-up/${followUp.id}")
                putExtra(EXTRA_ID, followUp.id)
            }
        val pending =
            PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        if (ScheduledCallAlarmScheduler(context).canScheduleExactAlarms()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, followUp.dueEpochMillis, pending)
                return
            } catch (_: SecurityException) {
                // Access was revoked between the check and the call; use the inexact alarm below.
            }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, followUp.dueEpochMillis, pending)
    }

    internal fun idFrom(intent: Intent?): String? = intent?.takeIf { it.action == ACTION_REMIND }?.getStringExtra(EXTRA_ID)
}

class FollowUpReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent?,
    ) {
        val id = FollowUpReminders.idFrom(intent) ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                FollowUpReminders.show(appContext, id)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

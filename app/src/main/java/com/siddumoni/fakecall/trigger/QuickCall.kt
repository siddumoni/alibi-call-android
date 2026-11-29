package com.siddumoni.fakecall.trigger

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import com.siddumoni.fakecall.MainActivity
import com.siddumoni.fakecall.R
import kotlinx.coroutines.CancellationException

/** Runs a quick call and turns the result into what the user sees. */
object QuickCall {
    suspend fun run(
        context: Context,
        delaySeconds: Int? = null,
    ): QuickCallOutcome =
        try {
            QuickCallTrigger(context).create(delaySeconds)
        } catch (exception: Exception) {
            if (exception is CancellationException) throw exception
            QuickCallOutcome.Failed
        }

    /** Deliberately short and plain: someone else may be looking at the screen. */
    fun showMessage(
        context: Context,
        outcome: QuickCallOutcome,
    ) {
        val message =
            when (outcome) {
                is QuickCallOutcome.Scheduled -> R.string.quick_call_scheduled
                QuickCallOutcome.Busy -> R.string.quick_call_busy
                QuickCallOutcome.NoCaller -> R.string.quick_call_requires_caller
                QuickCallOutcome.NotificationsBlocked -> R.string.quick_call_notifications_required
                QuickCallOutcome.ExactAlarmsBlocked -> R.string.quick_call_exact_required
                QuickCallOutcome.Failed -> R.string.quick_call_start_failed
            }
        Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
    }

    /** The screen where the user can fix [outcome], or null when there is nothing to fix. */
    fun fixIntent(
        context: Context,
        outcome: QuickCallOutcome,
    ): Intent? =
        when (outcome) {
            QuickCallOutcome.ExactAlarmsBlocked ->
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
            QuickCallOutcome.NotificationsBlocked ->
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            QuickCallOutcome.NoCaller -> Intent(context, MainActivity::class.java)
            else -> null
        }?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

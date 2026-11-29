package com.siddumoni.fakecall.trigger

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/**
 * Invisible entry point for the widget and app shortcuts: schedules a call and closes. It is not
 * exported, so other apps cannot start calls.
 */
class QuickCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreated activity must not schedule a second call.
        if (savedInstanceState != null) {
            finish()
            return
        }
        val delaySeconds = intent.getIntExtra(EXTRA_DELAY_SECONDS, 0).takeIf { it > 0 }
        lifecycleScope.launch {
            val outcome = QuickCall.run(applicationContext, delaySeconds)
            QuickCall.showMessage(applicationContext, outcome)
            QuickCall.fixIntent(applicationContext, outcome)?.let { fix ->
                try {
                    startActivity(fix)
                } catch (_: ActivityNotFoundException) {
                    // The message already says what is missing.
                }
            }
            finishAndRemoveTask()
        }
    }

    companion object {
        const val ACTION_QUICK_CALL = "com.siddumoni.fakecall.action.QUICK_CALL"
        const val EXTRA_DELAY_SECONDS = "com.siddumoni.fakecall.extra.DELAY_SECONDS"

        fun intent(
            context: Context,
            delaySeconds: Int? = null,
        ): Intent =
            Intent(context, QuickCallActivity::class.java).apply {
                action = ACTION_QUICK_CALL
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                delaySeconds?.let { putExtra(EXTRA_DELAY_SECONDS, it) }
            }
    }
}

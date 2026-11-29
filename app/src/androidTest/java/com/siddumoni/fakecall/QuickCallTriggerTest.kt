package com.siddumoni.fakecall

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.pm.ShortcutManager
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.siddumoni.fakecall.call.CallActivity
import com.siddumoni.fakecall.data.preferences.CallSettingsRepository
import com.siddumoni.fakecall.data.preferences.CallerPresetRepository
import com.siddumoni.fakecall.data.preferences.ScheduledCallRepository
import com.siddumoni.fakecall.notifications.ScheduledCallNotifications
import com.siddumoni.fakecall.scheduling.ScheduledCallAlarmScheduler
import com.siddumoni.fakecall.scheduling.ScheduledCallDeliveryMode
import com.siddumoni.fakecall.scheduling.ScheduledCallState
import com.siddumoni.fakecall.trigger.QuickCallActivity
import com.siddumoni.fakecall.trigger.QuickCallOutcome
import com.siddumoni.fakecall.trigger.QuickCallShortcuts
import com.siddumoni.fakecall.trigger.QuickCallTileService
import com.siddumoni.fakecall.trigger.QuickCallTrigger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class QuickCallTriggerTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val schedules = ScheduledCallRepository(context)
    private val presets = CallerPresetRepository(context)
    private val callerId = UUID.randomUUID().toString()

    @Before
    fun setUp() {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        // Only ever granted: revoking this access makes Android stop the app under test.
        shell("appops set ${context.packageName} SCHEDULE_EXACT_ALARM allow")
        runBlocking {
            clearSchedules()
            presets.save(callerId, "Asha", "")
            CallSettingsRepository(context).setTriggerCaller(callerId)
            CallSettingsRepository(context).setTriggerDelaySeconds(600)
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            clearSchedules()
            presets.delete(callerId)
            CallSettingsRepository(context).setTriggerDelaySeconds(1)
        }
    }

    @Test
    fun triggerSchedulesTheChosenCallerAfterTheDelayAndIgnoresRepeats() =
        runBlocking {
            val before = System.currentTimeMillis()

            val outcome = QuickCallTrigger(context).create()

            val call = (outcome as QuickCallOutcome.Scheduled).call
            assertEquals(callerId, call.callerPresetId)
            assertTrue(call.triggerAtEpochMillis in (before + 600_000L)..(System.currentTimeMillis() + 600_000L))
            assertEquals(
                ScheduledCallState.SCHEDULED,
                schedules.calls
                    .first()
                    .single()
                    .state,
            )
            assertEquals(ScheduledCallDeliveryMode.EXACT, call.deliveryMode)
            assertEquals(QuickCallOutcome.Busy, QuickCallTrigger(context).create())
            assertEquals(1, schedules.calls.first().size)
        }

    @Test
    fun shortcutDelayOverridesTheSavedDelay() =
        runBlocking {
            val before = System.currentTimeMillis()

            val outcome = QuickCallTrigger(context).create(delaySeconds = 60)

            val call = (outcome as QuickCallOutcome.Scheduled).call
            assertTrue(call.triggerAtEpochMillis in (before + 60_000L)..(System.currentTimeMillis() + 60_000L))
        }

    @Test
    fun oneSecondDelayRingsBeforeTheSystemAlarmMinimum() =
        runBlocking {
            CallSettingsRepository(context).setTriggerDelaySeconds(1)

            val call = (QuickCallTrigger(context).create() as QuickCallOutcome.Scheduled).call

            // Android would hold an alarm back for five seconds.
            val ringing =
                withTimeoutOrNull(4_000L) {
                    schedules.calls.first { calls ->
                        calls.any { it.id == call.id && it.state == ScheduledCallState.RINGING }
                    }
                }
            ScheduledCallNotifications.cancel(context, call.id)
            assertNotNull(ringing)
        }

    @Test
    fun appPublishesQuickCallShortcutsAndKeepsTheEntryPointPrivate() {
        QuickCallShortcuts.publish(context)

        val shortcuts = context.getSystemService(ShortcutManager::class.java).dynamicShortcuts
        assertEquals(setOf("call_10s", "call_1m", "call_5m"), shortcuts.map { it.id }.toSet())
        val manager = context.packageManager
        assertFalse(manager.getActivityInfo(ComponentName(context, QuickCallActivity::class.java), 0).exported)
        assertEquals(
            Manifest.permission.BIND_QUICK_SETTINGS_TILE,
            manager.getServiceInfo(ComponentName(context, QuickCallTileService::class.java), 0).permission,
        )
    }

    @Test
    fun callScreenIsPrivateAndNoAccessibilityServiceIsPackaged() {
        val manager = context.packageManager
        val activity = manager.getActivityInfo(ComponentName(context, CallActivity::class.java), 0)
        val services =
            manager.getPackageInfo(context.packageName, PackageManager.GET_SERVICES).services.orEmpty()

        assertFalse(activity.exported)
        assertTrue(services.none { service -> service.permission == Manifest.permission.BIND_ACCESSIBILITY_SERVICE })
    }

    private fun shell(command: String) {
        val output = instrumentation.uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(output).use { it.readBytes() }
    }

    private suspend fun clearSchedules() {
        schedules.calls.first().forEach {
            ScheduledCallAlarmScheduler(context).cancel(it.id)
            schedules.remove(it.id)
        }
    }
}

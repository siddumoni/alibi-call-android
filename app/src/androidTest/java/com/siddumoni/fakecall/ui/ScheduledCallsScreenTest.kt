package com.siddumoni.fakecall.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.siddumoni.fakecall.callers.CallerPreset
import com.siddumoni.fakecall.scheduling.ScheduledCall
import com.siddumoni.fakecall.scheduling.ScheduledCallDeliveryMode
import com.siddumoni.fakecall.scheduling.ScheduledCallOperationState
import com.siddumoni.fakecall.settings.ThemeSettings
import com.siddumoni.fakecall.ui.theme.AlibiCallTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.UUID

class ScheduledCallsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun scrollListTo(tag: String): SemanticsNodeInteraction {
        composeRule.onNodeWithTag("scheduled-calls-screen").performScrollToNode(hasTestTag(tag))
        return composeRule.onNodeWithTag(tag).performScrollTo()
    }

    @Test
    fun scheduleEditorSelectsExactByDefault() {
        val caller = CallerPreset(UUID.randomUUID().toString(), "Fictional caller", "")
        var saved: ScheduledCall? = null

        composeRule.setContent {
            AlibiCallTheme(settings = ThemeSettings.Default) {
                ScheduledCallsScreen(
                    calls = emptyList(),
                    callerPresets = listOf(caller),
                    operationState = ScheduledCallOperationState.IDLE,
                    notificationsAllowed = true,
                    exactAlarmAllowed = true,
                    onSave = { saved = it },
                    onCancel = {},
                    onDelete = {},
                    onRequestNotifications = {},
                    onRequestExactAlarms = {},
                    onClearOperationState = {},
                )
            }
        }

        scrollListTo("schedule-add-button").performClick()
        composeRule.onNodeWithText("Approximate").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Exact").performScrollTo().assertIsSelected()
        composeRule.onNodeWithTag("schedule-save-button").performClick()

        composeRule.runOnIdle {
            assertEquals(ScheduledCallDeliveryMode.EXACT, saved?.deliveryMode)
            assertEquals(caller.id, saved?.callerPresetId)
        }
    }

    @Test
    fun editRetainsScheduleIdentityAndDeleteFencesThePendingRecord() {
        val caller = CallerPreset(UUID.randomUUID().toString(), "Fictional caller", "")
        val schedule =
            ScheduledCall(
                id = UUID.randomUUID().toString(),
                callerPresetId = caller.id,
                triggerAtEpochMillis = System.currentTimeMillis() + 60_000,
                deliveryMode = ScheduledCallDeliveryMode.APPROXIMATE,
            )
        var edited: ScheduledCall? = null
        var cancelled: String? = null
        var deleted: String? = null
        val operationState = mutableStateOf(ScheduledCallOperationState.IDLE)

        composeRule.setContent {
            AlibiCallTheme(settings = ThemeSettings.Default) {
                ScheduledCallsScreen(
                    calls = listOf(schedule),
                    callerPresets = listOf(caller),
                    operationState = operationState.value,
                    notificationsAllowed = true,
                    exactAlarmAllowed = true,
                    onSave = {
                        edited = it
                        operationState.value = ScheduledCallOperationState.SAVED
                    },
                    onCancel = { cancelled = it },
                    onDelete = { deleted = it },
                    onRequestNotifications = {},
                    onRequestExactAlarms = {},
                    onClearOperationState = { operationState.value = ScheduledCallOperationState.IDLE },
                )
            }
        }

        scrollListTo("schedule-edit-${schedule.id}").performClick()
        composeRule.onNodeWithText("Exact").performScrollTo().performClick()
        composeRule.onNodeWithTag("schedule-save-button").performClick()
        composeRule.runOnIdle {
            assertEquals(schedule.id, edited?.id)
            assertEquals(ScheduledCallDeliveryMode.EXACT, edited?.deliveryMode)
        }

        scrollListTo("schedule-cancel-${schedule.id}").performClick()
        composeRule.runOnIdle { assertEquals(schedule.id, cancelled) }

        scrollListTo("schedule-delete-${schedule.id}").performClick()
        composeRule.onNodeWithTag("schedule-delete-confirm").performClick()
        composeRule.runOnIdle { assertEquals(schedule.id, deleted) }
    }

    @Test
    fun exactModeExplainsSpecialAccessAndNotificationRequirement() {
        val caller = CallerPreset(UUID.randomUUID().toString(), "Fictional caller", "")

        composeRule.setContent {
            AlibiCallTheme(settings = ThemeSettings.Default) {
                ScheduledCallsScreen(
                    calls = emptyList(),
                    callerPresets = listOf(caller),
                    operationState = ScheduledCallOperationState.IDLE,
                    notificationsAllowed = false,
                    exactAlarmAllowed = false,
                    onSave = {},
                    onCancel = {},
                    onDelete = {},
                    onRequestNotifications = {},
                    onRequestExactAlarms = {},
                    onClearOperationState = {},
                )
            }
        }

        scrollListTo("schedule-add-button").performClick()
        composeRule.onNodeWithText("Exact").performScrollTo().performClick()
        composeRule.onNodeWithText("Open Alarms & reminders settings").performScrollTo().assertExists()
        composeRule.onNodeWithText("Enable notifications").performScrollTo().assertExists()
    }

    @Test
    fun notificationSettingsButtonDelegatesToSystemSettings() {
        var opened = false
        composeRule.setContent {
            AlibiCallTheme(settings = ThemeSettings.Default) {
                ScheduledCallsScreen(
                    calls = emptyList(),
                    callerPresets = emptyList(),
                    operationState = ScheduledCallOperationState.IDLE,
                    notificationsAllowed = true,
                    exactAlarmAllowed = true,
                    onSave = {},
                    onCancel = {},
                    onDelete = {},
                    onRequestNotifications = {},
                    onRequestExactAlarms = {},
                    onOpenNotificationSettings = { opened = true },
                    onClearOperationState = {},
                )
            }
        }
        scrollListTo("schedule-notification-settings").performClick()
        composeRule.runOnIdle { assertEquals(true, opened) }
    }
}

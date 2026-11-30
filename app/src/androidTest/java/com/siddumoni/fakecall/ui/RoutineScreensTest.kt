package com.siddumoni.fakecall.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.siddumoni.fakecall.callers.CallerPreset
import com.siddumoni.fakecall.routines.CallScenario
import com.siddumoni.fakecall.routines.RecurringCall
import com.siddumoni.fakecall.routines.RoutineMessage
import com.siddumoni.fakecall.settings.ThemeSettings
import com.siddumoni.fakecall.ui.theme.AlibiCallTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID

class RoutineScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val caller = CallerPreset(UUID.randomUUID().toString(), "Fictional caller", "")

    @Test
    fun newScenarioIsSavedWithStandardValues() {
        var saved: CallScenario? = null
        composeRule.setContent {
            AlibiCallTheme(settings = ThemeSettings.Default) {
                ScenariosScreen(
                    scenarios = emptyList(),
                    callers = listOf(caller),
                    message = RoutineMessage.NONE,
                    notificationsAllowed = true,
                    exactAlarmAllowed = true,
                    onSave = { saved = it },
                    onDelete = {},
                    onStart = {},
                    onRequestNotifications = {},
                    onRequestExactAlarms = {},
                )
            }
        }

        composeRule.onNodeWithTag("scenario-add").performScrollTo().performClick()
        composeRule.onNodeWithTag("scenario-name").performScrollTo().performTextInput("Escape dinner")
        composeRule.onNodeWithTag("scenario-save").performClick()

        composeRule.runOnIdle {
            assertEquals("Escape dinner", saved?.name)
            assertEquals(caller.id, saved?.callerPresetId)
            assertEquals(300, saved?.delaySeconds)
            assertEquals(30, saved?.ringSeconds)
            assertEquals(0, saved?.talkSeconds)
        }
    }

    @Test
    fun newRepeatingCallKeepsTheChosenDays() {
        var saved: RecurringCall? = null
        composeRule.setContent {
            AlibiCallTheme(settings = ThemeSettings.Default) {
                RepeatingCallsScreen(
                    repeating = emptyList(),
                    scenarios = emptyList(),
                    callers = listOf(caller),
                    message = RoutineMessage.NONE,
                    notificationsAllowed = true,
                    exactAlarmAllowed = true,
                    onSave = { saved = it },
                    onEnabledChanged = { _, _ -> },
                    onSkipNext = {},
                    onDelete = {},
                    onRequestNotifications = {},
                    onRequestExactAlarms = {},
                )
            }
        }

        composeRule.onNodeWithTag("repeating-add").performScrollTo().performClick()
        composeRule.onNodeWithTag("repeating-day-MONDAY").performScrollTo().performClick()
        composeRule.onNodeWithTag("repeating-day-FRIDAY").performScrollTo().performClick()
        composeRule.onNodeWithTag("repeating-save").performClick()

        composeRule.runOnIdle {
            assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), saved?.days)
            assertEquals(LocalTime.of(17, 30), saved?.time)
        }
    }
}

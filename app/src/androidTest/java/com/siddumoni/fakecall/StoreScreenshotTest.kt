package com.siddumoni.fakecall

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.siddumoni.fakecall.callers.CallerPreset
import com.siddumoni.fakecall.routines.CallScenario
import com.siddumoni.fakecall.routines.RecurringCall
import com.siddumoni.fakecall.ui.Routines
import com.siddumoni.fakecall.scheduling.ScheduledCall
import com.siddumoni.fakecall.scheduling.ScheduledCallDeliveryMode
import com.siddumoni.fakecall.settings.CallScreenStyle
import com.siddumoni.fakecall.settings.CallSettings
import com.siddumoni.fakecall.settings.ThemeAppearance
import com.siddumoni.fakecall.settings.ThemeSettings
import com.siddumoni.fakecall.ui.AlibiCallApp
import com.siddumoni.fakecall.ui.AppScreen
import com.siddumoni.fakecall.ui.CallAccess
import com.siddumoni.fakecall.ui.call.CallPhase
import com.siddumoni.fakecall.ui.call.CallScreen
import com.siddumoni.fakecall.ui.theme.AlibiCallTheme
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

/** Exports the pictures used by the README and the store listing, with made-up sample data. */
class StoreScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val caller = CallerPreset("123e4567-e89b-12d3-a456-426614174000", "Mom", "+91 98765 43210")

    private val manager = CallerPreset("123e4567-e89b-12d3-a456-426614174002", "Manager", "")

    private val scenarios =
        listOf(
            CallScenario(
                id = "123e4567-e89b-12d3-a456-426614174003",
                name = "Escape dinner",
                callerPresetId = caller.id,
                talkSeconds = 30,
            ),
            CallScenario(
                id = "123e4567-e89b-12d3-a456-426614174004",
                name = "Meeting",
                callerPresetId = manager.id,
                delaySeconds = 600,
                ringSeconds = 20,
                talkSeconds = 60,
                followUpMinutes = 5,
            ),
        )

    private val repeating =
        listOf(
            RecurringCall(
                id = "123e4567-e89b-12d3-a456-426614174005",
                callerPresetId = caller.id,
                days = DayOfWeek.entries.take(5).toSet(),
                time = LocalTime.of(17, 30),
            ),
            RecurringCall(
                id = "123e4567-e89b-12d3-a456-426614174006",
                callerPresetId = manager.id,
                days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                time = LocalTime.of(8, 0),
                scenarioId = scenarios[1].id,
            ),
        )

    @Test
    fun exportAppScreens() {
        var screen by mutableStateOf(AppScreen.HOME)
        val schedule =
            ScheduledCall(
                id = "123e4567-e89b-12d3-a456-426614174001",
                callerPresetId = caller.id,
                triggerAtEpochMillis = System.currentTimeMillis() + 30 * 60_000L,
                deliveryMode = ScheduledCallDeliveryMode.EXACT,
            )
        composeRule.setContent {
            AlibiCallApp(
                settings = ThemeSettings(appearance = ThemeAppearance.LIGHT, dynamicColor = false),
                onAppearanceChanged = {},
                onPureBlackChanged = {},
                onDynamicColorChanged = {},
                saveFailed = false,
                screen = screen,
                onOpenThemeSettings = {},
                onBack = {},
                callerPresets = listOf(caller, manager),
                callSettings = CallSettings(),
                callAccess = CallAccess(),
                scheduledCalls = listOf(schedule),
                notificationsAllowed = true,
                exactAlarmAllowed = true,
                routines = Routines(scenarios = scenarios, repeating = repeating),
            )
        }

        listOf(
            AppScreen.HOME to "home",
            AppScreen.CALLER_PRESETS to "callers",
            AppScreen.SCHEDULES to "schedules",
            AppScreen.CALL_SETTINGS to "call-settings",
            AppScreen.THEME_SETTINGS to "appearance",
            AppScreen.ABOUT to "about",
            AppScreen.SCENARIOS to "scenarios",
            AppScreen.REPEATING to "repeating",
        ).forEach { (next, name) ->
            composeRule.runOnIdle { screen = next }
            composeRule.waitForIdle()
            save("app-$name.png", "app-root")
        }
    }

    @Test
    fun exportCallScreens() {
        var style by mutableStateOf(CallScreenStyle.GOOGLE_PHONE)
        var phase by mutableStateOf(CallPhase.INCOMING)
        val connectedAt = SystemClock.elapsedRealtime() - 42_000L
        composeRule.setContent {
            AlibiCallTheme {
                CallScreen(
                    style = style,
                    name = caller.displayName,
                    number = caller.numberLabel,
                    phase = phase,
                    connectedAtElapsedMillis = connectedAt,
                    onAnswer = {},
                    onHangUp = {},
                    modifier = Modifier.testTag("call-root"),
                )
            }
        }

        CallScreenStyle.entries.forEach { nextStyle ->
            listOf(CallPhase.INCOMING, CallPhase.ACTIVE).forEach { nextPhase ->
                composeRule.runOnIdle {
                    style = nextStyle
                    phase = nextPhase
                }
                composeRule.waitForIdle()
                val name = "${nextStyle.ordinal + 1}-${nextPhase.name.lowercase()}"
                save("call-style-$name.png", "call-root")
            }
        }
    }

    private fun save(
        fileName: String,
        tag: String,
    ) {
        val image = composeRule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        exportScreenshot("AlibiCallStore", fileName, image)
    }
}

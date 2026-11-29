package com.siddumoni.fakecall

import android.content.ContentValues
import android.os.SystemClock
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.platform.app.InstrumentationRegistry
import com.siddumoni.fakecall.callers.CallerPreset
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

/** Exports the pictures used by the README and the store listing, with made-up sample data. */
class StoreScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val caller = CallerPreset("123e4567-e89b-12d3-a456-426614174000", "Mom", "+91 98765 43210")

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
                callerPresets = listOf(caller),
                callSettings = CallSettings(),
                callAccess = CallAccess(),
                scheduledCalls = listOf(schedule),
                exactAlarmAllowed = true,
            )
        }

        listOf(
            AppScreen.HOME to "home",
            AppScreen.CALLER_PRESETS to "callers",
            AppScreen.SCHEDULES to "schedules",
            AppScreen.CALL_SETTINGS to "call-settings",
            AppScreen.THEME_SETTINGS to "appearance",
            AppScreen.ABOUT to "about",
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
                val name = "${nextStyle.name}-${nextPhase.name}".lowercase().replace('_', '-')
                save("call-style-$name.png", "call-root")
            }
        }
    }

    private fun save(
        fileName: String,
        tag: String,
    ) {
        val image = composeRule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AlibiCallStore")
            }
        val uri =
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore entry for $fileName")
        resolver.openOutputStream(uri).use { output ->
            checkNotNull(output) { "Could not open output stream for $fileName" }
            check(image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)) {
                "Could not encode $fileName"
            }
        }
    }
}

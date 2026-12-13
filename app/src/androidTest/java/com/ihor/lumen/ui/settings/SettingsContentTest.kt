package com.ihor.lumen.ui.settings

import android.text.format.DateFormat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.ihor.lumen.R
import com.ihor.lumen.data.sensors.LightLevel
import com.ihor.lumen.data.settings.ReminderCheckResult
import com.ihor.lumen.data.settings.ThemeMode
import com.ihor.lumen.data.settings.UserSettings
import com.ihor.lumen.ui.theme.LumenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class SettingsContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val state = SettingsUiState(isLoading = false, settings = UserSettings())

    @Test
    fun selectingAThemeReportsIt() {
        var selected: ThemeMode? = null
        show(state, onThemeModeChange = { selected = it })

        composeTestRule.onNodeWithText(context.getString(R.string.theme_system)).assertIsSelected()
        composeTestRule.onNodeWithText(context.getString(R.string.theme_adaptive)).performClick()

        assertEquals(ThemeMode.ADAPTIVE, selected)
    }

    @Test
    fun captionDescribesTheChosenTheme() {
        show(state.copy(settings = UserSettings(themeMode = ThemeMode.ADAPTIVE)))

        composeTestRule.onNodeWithText(context.getString(R.string.settings_theme_adaptive_caption, LightLevel.DARK_BELOW_LUX))
            .assertIsDisplayed()
    }

    @Test
    fun dailyReminderRowIsASwitch() {
        var enabled: Boolean? = null
        show(state, onRemindersChange = { enabled = it })

        composeTestRule.onNodeWithText(context.getString(R.string.settings_daily_reminder))
            .assertIsOn()
            .performClick()

        assertEquals(false, enabled)
    }

    @Test
    fun reminderTimeOpensAPickerAndSavesTheTime() {
        var saved: LocalTime? = null
        show(
            state.copy(settings = UserSettings(reminderTime = LocalTime.of(20, 15))),
            onReminderTimeChange = { saved = it }
        )

        composeTestRule.onNodeWithText(time(LocalTime.of(20, 15))).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.action_ok)).performClick()

        assertEquals(LocalTime.of(20, 15), saved)
    }

    @Test
    fun sensorsThatAreOffSayOff() {
        show(state.copy(settings = UserSettings(stepCounterEnabled = false, lightSensorEnabled = false)))

        composeTestRule.onNodeWithText(context.getString(R.string.settings_step_counter))
            .performScrollTo()
            .assertIsOff()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_light_sensor)).assertIsOff()
        assertEquals(
            2,
            composeTestRule.onAllNodesWithText(context.getString(R.string.settings_off))
                .fetchSemanticsNodes().size
        )
    }

    @Test
    fun deletingAllDataAsksFirst() {
        var deleted = false
        show(state, onDeleteAllData = { deleted = true })

        composeTestRule.onNodeWithText(context.getString(R.string.settings_delete_all))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_delete_all_title)).assertIsDisplayed()
        assertFalse(deleted)

        composeTestRule.onNodeWithText(context.getString(R.string.action_delete)).performClick()

        assertTrue(deleted)
        composeTestRule.onAllNodesWithText(context.getString(R.string.settings_delete_all_title))
            .fetchSemanticsNodes()
            .let { assertTrue(it.isEmpty()) }
    }

    @Test
    fun sensorRowsShowLiveReadings() {
        show(state.copy(lux = 12f, stepsToday = 6240))

        composeTestRule.onNodeWithText(context.getString(R.string.settings_light_sensor_lux, "12"))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.resources.getQuantityString(R.plurals.settings_step_counter_steps, 6240, "6,240")
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun missingSensorDisablesItsSwitch() {
        show(state.copy(hasLightSensor = false))

        composeTestRule.onNodeWithText(context.getString(R.string.settings_light_sensor_missing))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_light_sensor))
            .assertIsOff()
            .assertIsNotEnabled()
    }

    @Test
    fun stepCounterAsksForPermission() {
        var asked = false
        show(state.copy(stepPermissionGranted = false), onAllowStepCounter = { asked = true })

        composeTestRule.onNodeWithText(context.getString(R.string.settings_step_counter_needs_permission))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.action_allow)).performClick()

        assertTrue(asked)
    }

    @Test
    fun backgroundCheckShowsLastRunAndRunsNow() {
        var ran = false
        val checkedAt = LocalDate.now().atTime(20, 0).atZone(ZoneId.systemDefault()).toInstant()
        show(
            state.copy(settings = UserSettings(lastReminderCheck = ReminderCheckResult(checkedAt, 2))),
            onRunReminderCheck = { ran = true }
        )

        val open = context.resources.getQuantityString(R.plurals.settings_background_open, 2, 2)
        composeTestRule.onNodeWithText(
            context.getString(R.string.settings_background_last_today, time(LocalTime.of(20, 0)), open)
        ).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_run_now)).performClick()

        assertTrue(ran)
    }

    @Test
    fun remindersAskForNotificationPermission() {
        var asked = false
        show(state.copy(notificationsGranted = false), onAllowNotifications = { asked = true })

        composeTestRule.onNodeWithText(context.getString(R.string.settings_reminders_needs_permission))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.action_allow)).performClick()

        assertTrue(asked)
    }

    private fun time(value: LocalTime): String {
        val locale = Locale.getDefault()
        val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
        return value.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
    }

    private fun show(
        state: SettingsUiState,
        onThemeModeChange: (ThemeMode) -> Unit = {},
        onRemindersChange: (Boolean) -> Unit = {},
        onReminderTimeChange: (LocalTime) -> Unit = {},
        onDeleteAllData: () -> Unit = {},
        onAllowStepCounter: () -> Unit = {},
        onAllowNotifications: () -> Unit = {},
        onRunReminderCheck: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            LumenTheme {
                SettingsContent(
                    state = state,
                    onThemeModeChange = onThemeModeChange,
                    onRemindersChange = onRemindersChange,
                    onReminderTimeChange = onReminderTimeChange,
                    onStepCounterChange = {},
                    onLightSensorChange = {},
                    onDeleteAllData = onDeleteAllData,
                    onAllowStepCounter = onAllowStepCounter,
                    onAllowNotifications = onAllowNotifications,
                    onRunReminderCheck = onRunReminderCheck
                )
            }
        }
    }
}

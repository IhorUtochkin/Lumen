package com.ihor.lumen.ui.settings

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.TimePickerDisplayMode
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.ihor.lumen.R
import com.ihor.lumen.data.sensors.LightLevel
import com.ihor.lumen.data.sensors.postNotificationsPermission
import com.ihor.lumen.data.settings.ReminderCheckResult
import com.ihor.lumen.data.settings.ThemeMode
import com.ihor.lumen.ui.AppViewModelProvider
import com.ihor.lumen.ui.components.fadingVerticalScroll
import com.ihor.lumen.ui.components.CheckSwitch
import com.ihor.lumen.ui.components.Lumi
import com.ihor.lumen.ui.components.MascotMood
import com.ihor.lumen.ui.components.formatNumber
import com.ihor.lumen.ui.components.formatTime
import com.ihor.lumen.ui.components.rememberPatternFormatter
import com.ihor.lumen.ui.components.rememberPermissionRequest
import com.ihor.lumen.ui.components.rememberStepPermissionRequest
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt

// Settings tab: theme, reminders, sensors and "delete all data". Each section is its own composable further down.
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.settings_data_deleted)
    val requestStepPermission = rememberStepPermissionRequest(onResult = viewModel::refreshStepPermission)
    val requestNotifications = rememberPermissionRequest(
        permission = postNotificationsPermission(),
        onResult = viewModel::refreshNotificationPermission
    )
    // Notifications can be switched off in the phone's settings while we're away, so check again when we come back
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshNotificationPermission()
        onPauseOrDispose {}
    }
    LaunchedEffect(state.dataDeleted) {
        if (state.dataDeleted) {
            snackbarHostState.showSnackbar(deletedMessage)
            viewModel.dataDeletedShown()
        }
    }
    SettingsContent(
        state = state,
        onThemeModeChange = viewModel::setThemeMode,
        // Turning reminders on also asks for the notification permission if we don't have it yet (Android 13+)
        onRemindersChange = { enabled ->
            viewModel.setRemindersEnabled(enabled)
            if (enabled && !state.notificationsGranted) requestNotifications()
        },
        onReminderTimeChange = viewModel::setReminderTime,
        onStepCounterChange = viewModel::setStepCounterEnabled,
        onLightSensorChange = viewModel::setLightSensorEnabled,
        onDeleteAllData = viewModel::deleteAllData,
        modifier = modifier,
        onAllowStepCounter = requestStepPermission,
        onAllowNotifications = requestNotifications,
        onRunReminderCheck = viewModel::runReminderCheckNow,
        snackbarHostState = snackbarHostState
    )
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onReminderTimeChange: (LocalTime) -> Unit,
    onStepCounterChange: (Boolean) -> Unit,
    onLightSensorChange: (Boolean) -> Unit,
    onDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier,
    onAllowStepCounter: () -> Unit = {},
    onAllowNotifications: () -> Unit = {},
    onRunReminderCheck: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val wide = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    val settings = state.settings

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (state.isLoading) return@Scaffold
        val appearance: @Composable ColumnScope.() -> Unit = {
            AppearanceSection(state = state, onThemeModeChange = onThemeModeChange)
        }
        val reminders: @Composable ColumnScope.() -> Unit = {
            RemindersSection(
                state = state,
                onRemindersChange = onRemindersChange,
                onEditTime = { showTimePicker = true },
                onAllowNotifications = onAllowNotifications,
                onRunReminderCheck = onRunReminderCheck
            )
        }
        val sensors: @Composable ColumnScope.() -> Unit = {
            SensorsSection(
                state = state,
                onStepCounterChange = onStepCounterChange,
                onLightSensorChange = onLightSensorChange,
                onAllowStepCounter = onAllowStepCounter
            )
        }
        val data: @Composable ColumnScope.() -> Unit = {
            DataSection(onDelete = { showDeleteDialog = true })
        }
        if (wide) {
            Row(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .fadingVerticalScroll()
                        .padding(bottom = 16.dp)
                ) {
                    SettingsTitle()
                    appearance()
                    sensors()
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .fadingVerticalScroll()
                        .padding(bottom = 16.dp)
                ) {
                    reminders()
                    data()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .fadingVerticalScroll()
                    .padding(bottom = 16.dp)
            ) {
                SettingsTitle()
                appearance()
                reminders()
                sensors()
                data()
            }
        }
    }

    // Dialogs are shown and hidden with a boolean. showTimePicker is rememberSaveable, so the dialog stays open on rotation
    if (showTimePicker) {
        ReminderTimeDialog(
            initial = settings.reminderTime,
            onDismiss = { showTimePicker = false },
            onConfirm = { time ->
                showTimePicker = false
                onReminderTimeChange(time)
            }
        )
    }
    if (showDeleteDialog) {
        DeleteAllDataDialog(
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                onDeleteAllData()
            }
        )
    }
}

@Composable
private fun SettingsTitle() {
    Text(
        text = stringResource(R.string.nav_settings),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { heading() }
    )
}

@Composable
private fun SectionHeader(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp)
            .semantics { heading() }
    )
}

@Composable
private fun AppearanceSection(state: SettingsUiState, onThemeModeChange: (ThemeMode) -> Unit) {
    val themeMode = state.settings.themeMode
    SectionHeader(R.string.settings_appearance)
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        ThemeMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == themeMode,
                onClick = { onThemeModeChange(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                label = {
                    Text(
                        text = stringResource(mode.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
    Text(
        text = themeCaption(state),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
}

@Composable
private fun RemindersSection(
    state: SettingsUiState,
    onRemindersChange: (Boolean) -> Unit,
    onEditTime: () -> Unit,
    onAllowNotifications: () -> Unit,
    onRunReminderCheck: () -> Unit
) {
    val settings = state.settings
    val needsPermission = settings.remindersEnabled && !state.notificationsGranted
    SectionHeader(R.string.settings_reminders)
    SwitchItem(
        icon = R.drawable.ic_notifications,
        title = stringResource(R.string.settings_daily_reminder),
        supporting = stringResource(
            when {
                !settings.remindersEnabled -> R.string.settings_off
                needsPermission -> R.string.settings_reminders_needs_permission
                else -> R.string.settings_daily_reminder_on
            }
        ),
        checked = settings.remindersEnabled,
        onCheckedChange = onRemindersChange,
        trailing = if (needsPermission) {
            {
                TextButton(onClick = onAllowNotifications) {
                    Text(stringResource(R.string.action_allow))
                }
            }
        } else {
            null
        }
    )
    SettingsItem(
        icon = R.drawable.ic_schedule,
        title = stringResource(R.string.settings_reminder_time),
        supporting = stringResource(R.string.settings_every_day),
        modifier = Modifier.clickable(
            onClickLabel = stringResource(R.string.settings_change_reminder_time),
            role = Role.Button,
            onClick = onEditTime
        ),
        trailing = {
            Text(
                text = formatTime(settings.reminderTime),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    )
    SettingsItem(
        icon = R.drawable.ic_sync,
        // The WorkManager row: when the background check last ran, plus the "Run now" button
        title = stringResource(R.string.settings_background_check),
        supporting = backgroundCheckText(settings.lastReminderCheck),
        trailing = {
            TextButton(onClick = onRunReminderCheck, enabled = settings.remindersEnabled) {
                Text(stringResource(R.string.settings_run_now))
            }
        }
    )
}

@Composable
private fun SensorsSection(
    state: SettingsUiState,
    onStepCounterChange: (Boolean) -> Unit,
    onLightSensorChange: (Boolean) -> Unit,
    onAllowStepCounter: () -> Unit
) {
    val settings = state.settings
    // Each case gets its own text: no sensor (like the emulator), switched off, needs permission, or the live count
    val stepsOn = state.hasStepCounter && settings.stepCounterEnabled
    val needsPermission = stepsOn && !state.stepPermissionGranted
    SectionHeader(R.string.settings_sensors)
    SwitchItem(
        icon = R.drawable.ic_directions_walk,
        title = stringResource(R.string.settings_step_counter),
        supporting = when {
            !state.hasStepCounter -> stringResource(R.string.settings_step_counter_missing)
            !settings.stepCounterEnabled -> stringResource(R.string.settings_off)
            needsPermission -> stringResource(R.string.settings_step_counter_needs_permission)
            state.stepsToday != null -> pluralStringResource(
                R.plurals.settings_step_counter_steps,
                state.stepsToday,
                formatNumber(state.stepsToday)
            )
            else -> stringResource(R.string.settings_step_counter_on)
        },
        checked = stepsOn,
        enabled = state.hasStepCounter,
        onCheckedChange = onStepCounterChange,
        trailing = if (needsPermission) {
            {
                TextButton(onClick = onAllowStepCounter) {
                    Text(stringResource(R.string.action_allow))
                }
            }
        } else {
            null
        }
    )
    val lightOn = state.hasLightSensor && settings.lightSensorEnabled
    SwitchItem(
        icon = R.drawable.ic_light_mode,
        title = stringResource(R.string.settings_light_sensor),
        supporting = when {
            !state.hasLightSensor -> stringResource(R.string.settings_light_sensor_missing)
            !settings.lightSensorEnabled -> stringResource(R.string.settings_off)
            state.lux != null -> stringResource(R.string.settings_light_sensor_lux, formatLux(state.lux))
            else -> stringResource(R.string.settings_light_sensor_on)
        },
        checked = lightOn,
        enabled = state.hasLightSensor,
        onCheckedChange = onLightSensorChange
    )
}

// For Adaptive it shows the live lux reading, so you can actually see why the theme changed
@Composable
private fun themeCaption(state: SettingsUiState): String {
    val settings = state.settings
    return when {
        settings.themeMode != ThemeMode.ADAPTIVE -> stringResource(settings.themeMode.captionRes)
        !state.hasLightSensor || !settings.lightSensorEnabled ->
            stringResource(R.string.settings_theme_adaptive_needs_sensor)
        state.lux != null -> stringResource(
            R.string.settings_theme_adaptive_caption_now,
            LightLevel.DARK_BELOW_LUX,
            formatLux(state.lux)
        )
        else -> stringResource(R.string.settings_theme_adaptive_caption, LightLevel.DARK_BELOW_LUX)
    }
}

@Composable
private fun formatLux(lux: Float): String = formatNumber(lux.roundToInt())

@Composable
private fun backgroundCheckText(result: ReminderCheckResult?): String {
    if (result == null) return stringResource(R.string.settings_background_never)
    val zone = ZoneId.systemDefault()
    val checkedAt = result.checkedAt.atZone(zone)
    val open = if (result.openHabits == 0) {
        stringResource(R.string.settings_background_all_done)
    } else {
        pluralStringResource(R.plurals.settings_background_open, result.openHabits, result.openHabits)
    }
    val time = formatTime(checkedAt.toLocalTime())
    return if (checkedAt.toLocalDate() == LocalDate.now(zone)) {
        stringResource(R.string.settings_background_last_today, time, open)
    } else {
        val date = checkedAt.toLocalDate().format(rememberPatternFormatter("MMMd"))
        stringResource(R.string.settings_background_last_day, date, time, open)
    }
}

@Composable
private fun DataSection(onDelete: () -> Unit) {
    SectionHeader(R.string.settings_data)
    SettingsItem(
        icon = R.drawable.ic_delete_forever,
        title = stringResource(R.string.settings_delete_all),
        supporting = stringResource(R.string.settings_delete_all_supporting),
        danger = true,
        modifier = Modifier.clickable(role = Role.Button, onClick = onDelete),
        trailing = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}

@Composable
private fun SwitchItem(
    @DrawableRes icon: Int,
    title: String,
    supporting: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    SettingsItem(
        icon = icon,
        title = title,
        supporting = supporting,
        modifier = Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange
        ),
        trailing = trailing ?: { CheckSwitch(checked = checked, enabled = enabled) }
    )
}

@Composable
private fun SettingsItem(
    @DrawableRes icon: Int,
    title: String,
    supporting: String,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    ListItem(
        headlineContent = { Text(title, color = if (danger) colors.error else colors.onSurface) },
        supportingContent = { Text(supporting) },
        leadingContent = {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = if (danger) colors.error else colors.onSurfaceVariant
            )
        },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    initial: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit
) {
    val context = LocalContext.current
    val pickerState = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        // Follow the phone's 12h / 24h setting
        is24Hour = DateFormat.is24HourFormat(context)
    )
    var displayMode by rememberSaveable(stateSaver = DisplayModeSaver) {
        mutableStateOf(TimePickerDisplayMode.Picker)
    }
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { TimePickerDialogDefaults.Title(displayMode = displayMode) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(pickerState.hour, pickerState.minute)) }) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
        modeToggleButton = {
            TimePickerDialogDefaults.DisplayModeToggle(
                onDisplayModeChange = {
                    displayMode = if (displayMode == TimePickerDisplayMode.Picker) {
                        TimePickerDisplayMode.Input
                    } else {
                        TimePickerDisplayMode.Picker
                    }
                },
                displayMode = displayMode
            )
        }
    ) {
        if (displayMode == TimePickerDisplayMode.Picker) {
            TimePicker(state = pickerState)
        } else {
            TimeInput(state = pickerState)
        }
    }
}

// rememberSaveable can't save TimePickerDisplayMode by itself, so it's stored as a Boolean
private val DisplayModeSaver = Saver<TimePickerDisplayMode, Boolean>(
    save = { it == TimePickerDisplayMode.Input },
    restore = { input -> if (input) TimePickerDisplayMode.Input else TimePickerDisplayMode.Picker }
)

@Composable
private fun DeleteAllDataDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Lumi(mood = MascotMood.SAD, modifier = Modifier.size(80.dp)) },
        title = {
            Text(
                text = stringResource(R.string.settings_delete_all_title),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(R.string.settings_delete_all_body),
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
        ThemeMode.ADAPTIVE -> R.string.theme_adaptive
    }

private val ThemeMode.captionRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system_caption
        ThemeMode.LIGHT -> R.string.settings_theme_light_caption
        ThemeMode.DARK -> R.string.settings_theme_dark_caption
        ThemeMode.ADAPTIVE -> R.string.settings_theme_adaptive_needs_sensor
    }

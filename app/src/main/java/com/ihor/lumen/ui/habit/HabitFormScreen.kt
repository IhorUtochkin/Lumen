package com.ihor.lumen.ui.habit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.ihor.lumen.R
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.ui.AppViewModelProvider
import com.ihor.lumen.ui.components.ShakeState
import com.ihor.lumen.ui.components.shake
import com.ihor.lumen.ui.components.fadingVerticalScroll
import com.ihor.lumen.ui.components.CheckSwitch
import com.ihor.lumen.ui.components.currentLocale
import com.ihor.lumen.ui.components.drawableRes
import com.ihor.lumen.ui.components.formatTime
import com.ihor.lumen.ui.components.labelRes
import com.ihor.lumen.ui.components.weekStartingOn
import java.time.DayOfWeek
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.TextStyle

@Composable
fun HabitFormScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Saved -> close the form
    LaunchedEffect(state.isFinished) {
        if (state.isFinished) onClose()
    }

    HabitFormContent(
        state = state,
        onNameChange = viewModel::updateName,
        onIconSelect = viewModel::selectIcon,
        onCategorySelect = viewModel::selectCategory,
        onTargetChange = viewModel::updateTarget,
        onUnitChange = viewModel::updateUnit,
        onDayToggle = viewModel::toggleDay,
        onReminderChange = viewModel::setReminder,
        onSave = viewModel::save,
        onClose = onClose,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitFormContent(
    state: HabitFormUiState,
    onNameChange: (String) -> Unit,
    onIconSelect: (HabitIcon) -> Unit,
    onCategorySelect: (HabitCategory) -> Unit,
    onTargetChange: (String) -> Unit,
    onUnitChange: (String) -> Unit,
    onDayToggle: (DayOfWeek) -> Unit,
    onReminderChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wide = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val nameFocus = remember { FocusRequester() }
    val shake = remember { ShakeState() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var focusedOnce by rememberSaveable { mutableStateOf(false) }

    // New habit: put the cursor in the name field straight away. Only once, so rotating doesn't pop the keyboard up again
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading && !state.isEditing && !focusedOnce) {
            focusedOnce = true
            nameFocus.requestFocus()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (state.isEditing) R.string.title_edit_habit else R.string.title_new_habit))
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.cd_close)
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            // Invalid form: the fields with errors shake and the phone gives a short "reject" buzz
                            if (state.form.validate().isNotEmpty()) {
                                haptics.performHapticFeedback(HapticFeedbackType.Reject)
                                scope.launch { shake.shake() }
                            }
                            onSave()
                        },
                        enabled = !state.isLoading && !state.isSaving) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.isLoading) return@Scaffold
        val form = state.form
        val errors = state.errors
        val scrolling = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
            .fadingVerticalScroll()

        val nameField = @Composable {
            FormTextField(
                value = form.name,
                onValueChange = onNameChange,
                label = stringResource(R.string.field_habit_name),
                hint = stringResource(R.string.field_habit_name_hint),
                error = if (FormError.NAME_REQUIRED in errors) stringResource(R.string.error_name_required) else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(nameFocus)
                    .shake(shake, FormError.NAME_REQUIRED in errors)
            )
        }
        val targetFields = @Composable {
            Box(Modifier.shake(shake, FormError.TARGET_INVALID in errors)) {
                TargetFields(
                    target = form.target,
                    unit = form.unit,
                    targetError = FormError.TARGET_INVALID in errors,
                    onTargetChange = onTargetChange,
                    onUnitChange = onUnitChange
                )
            }
        }
        val reminder = @Composable {
            ReminderCard(
                enabled = form.reminderEnabled,
                time = state.reminderTime,
                onChange = onReminderChange
            )
        }
        val sectionGap = if (wide) 8.dp else 12.dp
        val iconSection = @Composable {
            FormSection(stringResource(R.string.form_icon), sectionGap) {
                IconPicker(selected = form.icon, onSelect = onIconSelect)
            }
        }
        val categorySection = @Composable {
            FormSection(stringResource(R.string.form_category), sectionGap) {
                CategoryPicker(selected = form.category, onSelect = onCategorySelect)
            }
        }
        val daysSection = @Composable {
            FormSection(stringResource(R.string.form_repeat_on), sectionGap) {
                Box(Modifier.shake(shake, FormError.DAYS_REQUIRED in errors)) {
                    DayPicker(
                        selected = form.repeatDays,
                        showError = FormError.DAYS_REQUIRED in errors,
                        onToggle = onDayToggle
                    )
                }
            }
        }

        // Landscape: two columns (name, target, reminder | icon, category, days). Portrait: one long column
        if (wide) {
            Row(
                modifier = scrolling.padding(PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp)),
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    nameField()
                    targetFields()
                    reminder()
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    iconSection()
                    categorySection()
                    daysSection()
                }
            }
        } else {
            Column(
                modifier = scrolling.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                nameField()
                iconSection()
                categorySection()
                FormSection(stringResource(R.string.form_daily_target), sectionGap) { targetFields() }
                daysSection()
                reminder()
            }
        }
    }
}

@Composable
private fun FormSection(title: String, gap: Dp, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() }
        )
        content()
    }
}

@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String,
    error: String?,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        supportingText = { Text(error ?: hint) },
        isError = error != null,
        trailingIcon = if (error != null) {
            { Icon(painterResource(R.drawable.ic_error), contentDescription = null) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = keyboardOptions
    )
}

@Composable
private fun TargetFields(
    target: String,
    unit: String,
    targetError: Boolean,
    onTargetChange: (String) -> Unit,
    onUnitChange: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FormTextField(
            value = target,
            onValueChange = onTargetChange,
            label = stringResource(R.string.field_amount),
            hint = stringResource(R.string.field_amount_hint),
            error = if (targetError) stringResource(R.string.error_target_invalid) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            modifier = Modifier.weight(1f)
        )
        FormTextField(
            value = unit,
            onValueChange = onUnitChange,
            label = stringResource(R.string.field_unit),
            hint = stringResource(R.string.field_unit_hint),
            error = null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun IconPicker(selected: HabitIcon, onSelect: (HabitIcon) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        HabitIcon.entries.forEach { icon ->
            val isSelected = icon == selected
            val label = stringResource(icon.labelRes)
            val colors = MaterialTheme.colorScheme
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.primaryContainer else colors.surfaceContainerHigh)
                    .then(if (isSelected) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(icon) }
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(icon.drawableRes),
                    contentDescription = null,
                    tint = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CategoryPicker(selected: HabitCategory, onSelect: (HabitCategory) -> Unit) {
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HabitCategory.entries.forEach { category ->
            val isSelected = category == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(category) },
                label = { Text(stringResource(category.labelRes)) },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    }
                } else {
                    null
                }
            )
        }
    }
}

// Day toggles start on the region's first day of the week (Sunday on the US emulator, Monday in Ireland)
@Composable
private fun DayPicker(selected: Set<DayOfWeek>, showError: Boolean, onToggle: (DayOfWeek) -> Unit) {
    val locale = currentLocale()
    val days = remember(locale) { weekStartingOn(locale) }
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { day ->
                val isSelected = day in selected
                val name = day.getDisplayName(TextStyle.FULL, locale)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .then(
                            if (isSelected) {
                                Modifier.background(colors.primary)
                            } else {
                                Modifier.border(1.dp, colors.outline, CircleShape)
                            }
                        )
                        .toggleable(value = isSelected, role = Role.Checkbox) { onToggle(day) }
                        .semantics { contentDescription = name },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.getDisplayName(TextStyle.NARROW, locale),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }
            }
        }
        if (showError) {
            Text(
                text = stringResource(R.string.error_days_required),
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun ReminderCard(enabled: Boolean, time: LocalTime, onChange: (Boolean) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .toggleable(value = enabled, role = Role.Switch, onValueChange = onChange)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_notifications),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.form_remind_me),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (enabled) {
                        stringResource(R.string.form_remind_me_on, formatTime(time))
                    } else {
                        stringResource(R.string.form_remind_me_off)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CheckSwitch(checked = enabled)
        }
    }
}

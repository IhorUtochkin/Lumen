package com.ihor.lumen.ui.habit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import coil3.compose.AsyncImage
import com.ihor.lumen.R
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitStats
import com.ihor.lumen.ui.AppViewModelProvider
import com.ihor.lumen.ui.components.Lumi
import com.ihor.lumen.ui.components.MascotMood
import com.ihor.lumen.ui.components.currentLocale
import com.ihor.lumen.ui.components.drawableRes
import com.ihor.lumen.ui.components.formatNumber
import com.ihor.lumen.ui.components.formatTime
import com.ihor.lumen.ui.components.labelRes
import com.ihor.lumen.ui.components.rememberPatternFormatter
import com.ihor.lumen.ui.components.weekStartingOn
import java.io.File
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle

@Composable
fun HabitDetailScreen(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitDetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isGone) {
        if (state.isGone) onBack()
    }

    HabitDetailContent(
        state = state,
        onBack = onBack,
        onEdit = onEdit,
        onCheckIn = onCheckIn,
        onDelete = viewModel::deleteHabit,
        onPreviousMonth = viewModel::showPreviousMonth,
        onNextMonth = viewModel::showNextMonth,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailContent(
    state: HabitDetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onCheckIn: () -> Unit,
    onDelete: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wide = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val habit = state.habit
    val calendar = state.calendar
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = habit?.name.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    if (habit != null) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = stringResource(R.string.action_edit)
                            )
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(R.string.action_delete)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!wide && habit != null) {
                CheckInBar(onCheckIn = onCheckIn)
            }
        }
    ) { innerPadding ->
        if (habit == null || calendar == null) return@Scaffold
        val today = state.today ?: return@Scaffold
        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HabitSummary(habit, state.reminderTime, compact = true)
                        StatsRow(state.stats)
                        RecentCheckIns(habit, state.recentCheckIns, today)
                        Spacer(Modifier.height(72.dp))
                    }
                    ExtendedFloatingActionButton(
                        onClick = onCheckIn,
                        icon = { Icon(painterResource(R.drawable.ic_photo_camera), contentDescription = null) },
                        text = { Text(stringResource(R.string.action_check_in)) },
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }
                Column(
                    Modifier
                        .width(340.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    HabitCalendarCard(
                        calendar = calendar,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        compact = true
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HabitSummary(habit, state.reminderTime, compact = false)
                StatsRow(state.stats)
                HabitCalendarCard(
                    calendar = calendar,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
                RecentCheckIns(habit, state.recentCheckIns, today)
            }
        }
    }

    if (confirmDelete && habit != null) {
        DeleteHabitDialog(
            habitName = habit.name,
            streak = state.stats.currentStreak,
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun CheckInBar(onCheckIn: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Box(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Button(
                onClick = onCheckIn,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_photo_camera),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.action_check_in_photo))
            }
        }
    }
}

@Composable
private fun HabitSummary(habit: Habit, reminderTime: LocalTime, compact: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 56.dp else 64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(habit.icon.drawableRes),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
        ) {
            Text(
                text = targetText(habit),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = scheduleText(habit, reminderTime),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        CategoryTag(habit.category)
    }
}

@Composable
private fun CategoryTag(category: HabitCategory) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(category.labelRes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatsRow(stats: HabitStats) {
    val locale = currentLocale()
    val percent = remember(locale) { NumberFormat.getPercentInstance(locale) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val tile = Modifier
            .weight(1f)
            .fillMaxHeight()
        StatTile(
            icon = R.drawable.ic_local_fire_department,
            value = formatNumber(stats.currentStreak),
            label = stringResource(R.string.stat_current_streak),
            modifier = tile
        )
        StatTile(
            icon = R.drawable.ic_emoji_events,
            value = formatNumber(stats.bestStreak),
            label = stringResource(R.string.stat_best_streak),
            modifier = tile
        )
        StatTile(
            icon = R.drawable.ic_check_circle,
            value = percent.format(stats.completionRate),
            label = stringResource(R.string.stat_last_30_days),
            modifier = tile
        )
    }
}

@Composable
private fun StatTile(icon: Int, value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentCheckIns(habit: Habit, checkIns: List<CheckIn>, today: LocalDate) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.detail_recent_check_ins),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            if (checkIns.isEmpty()) {
                Text(
                    text = stringResource(R.string.detail_no_check_ins),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                checkIns.forEach { checkIn -> CheckInRow(habit, checkIn, today) }
            }
        }
    }
}

@Composable
private fun CheckInRow(habit: Habit, checkIn: CheckIn, today: LocalDate) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (checkIn.photoPath != null) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_image),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
                AsyncImage(
                    model = File(checkIn.photoPath),
                    contentDescription = stringResource(R.string.cd_check_in_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = checkInTitle(checkIn, today),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = checkInDetail(habit, checkIn),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        checkIn.mood?.let { mood ->
            Icon(
                painter = painterResource(mood.drawableRes),
                contentDescription = stringResource(mood.labelRes),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DeleteHabitDialog(
    habitName: String,
    streak: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Lumi(mood = MascotMood.SAD, modifier = Modifier.size(80.dp)) },
        title = {
            Text(
                text = stringResource(R.string.delete_title, habitName),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = if (streak > 0) {
                    pluralStringResource(R.plurals.delete_body_streak, streak, streak)
                } else {
                    stringResource(R.string.delete_body)
                },
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun targetText(habit: Habit): String {
    val amount = formatNumber(habit.dailyTarget)
    return if (habit.unit.isBlank()) {
        pluralStringResource(R.plurals.detail_target_times, habit.dailyTarget, amount)
    } else {
        stringResource(R.string.detail_target, amount, habit.unit)
    }
}

@Composable
private fun scheduleText(habit: Habit, reminderTime: LocalTime): String {
    val locale = currentLocale()
    val days = habit.repeatDays
    val schedule = when (days) {
        DayOfWeek.entries.toSet() -> stringResource(R.string.detail_every_day)
        WEEKDAYS -> stringResource(R.string.detail_weekdays)
        WEEKEND -> stringResource(R.string.detail_weekends)
        else -> remember(days, locale) {
            weekStartingOn(locale)
                .filter { it in days }
                .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale) }
        }
    }
    return if (habit.reminderEnabled) {
        stringResource(R.string.detail_schedule_reminder, schedule, formatTime(reminderTime))
    } else {
        schedule
    }
}

@Composable
private fun checkInTitle(checkIn: CheckIn, today: LocalDate): String {
    val time = formatTime(checkIn.loggedAt.atZone(ZoneId.systemDefault()).toLocalTime())
    val dateFormatter = rememberPatternFormatter("EEEdMMM")
    return when (checkIn.date) {
        today -> stringResource(R.string.check_in_today, time)
        today.minusDays(1) -> stringResource(R.string.check_in_yesterday, time)
        else -> stringResource(R.string.check_in_on, checkIn.date.format(dateFormatter), time)
    }
}

@Composable
private fun checkInDetail(habit: Habit, checkIn: CheckIn): String {
    val amount = if (checkIn.amount == 0) {
        stringResource(R.string.check_in_extra)
    } else if (habit.unit.isBlank() && habit.dailyTarget <= 1) {
        stringResource(R.string.check_in_done)
    } else {
        stringResource(R.string.check_in_amount, formatNumber(checkIn.amount), habit.unit).trim()
    }
    val note = checkIn.note?.takeIf { it.isNotBlank() } ?: return amount
    return stringResource(R.string.check_in_with_note, amount, note)
}

private val WEEKDAYS = setOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY
)

private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

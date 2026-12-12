package com.ihor.lumen.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ihor.lumen.R
import com.ihor.lumen.data.model.HabitTracking
import com.ihor.lumen.data.model.HabitWithStats
import com.ihor.lumen.ui.components.HabitProgressBar
import com.ihor.lumen.ui.components.drawableRes
import java.text.NumberFormat

@Composable
fun HabitCard(
    item: HabitWithStats,
    onOpen: () -> Unit,
    onPhotoCheckIn: () -> Unit,
    onToggleDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val habit = item.habit
    val stats = item.stats
    Surface(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(habit.icon.drawableRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = progressText(item),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StreakLabel(days = stats.currentStreak)
                HabitProgressBar(
                    progress = stats.todayAmount.toFloat() / habit.dailyTarget.coerceAtLeast(1)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPhotoCheckIn) {
                    Icon(
                        painter = painterResource(R.drawable.ic_photo_camera),
                        contentDescription = stringResource(R.string.cd_photo_check_in, habit.name),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CheckButton(done = stats.doneToday, habitName = habit.name, onToggle = onToggleDone)
            }
        }
    }
}

@Composable
private fun StreakLabel(days: Int) {
    val color = if (days > 0) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_local_fire_department),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = color
        )
        Text(
            text = if (days > 0) {
                pluralStringResource(R.plurals.habit_streak, days, days)
            } else {
                stringResource(R.string.habit_no_streak)
            },
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}

@Composable
private fun CheckButton(done: Boolean, habitName: String, onToggle: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val description = stringResource(R.string.cd_mark_done, habitName)
    val shape = if (done) {
        Modifier.background(MaterialTheme.colorScheme.primary)
    } else {
        Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(CircleShape)
            .then(shape)
            .toggleable(value = done, role = Role.Checkbox) { checked ->
                haptics.performHapticFeedback(
                    if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                )
                onToggle()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        if (done) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
private fun progressText(item: HabitWithStats): String {
    val habit = item.habit
    val stats = item.stats
    if (habit.dailyTarget <= 1) {
        return stringResource(if (stats.doneToday) R.string.habit_done else R.string.habit_not_done)
    }
    val locale = LocalConfiguration.current.locales[0]
    val numbers = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val base = stringResource(
        R.string.habit_progress,
        numbers.format(stats.todayAmount),
        numbers.format(habit.dailyTarget),
        habit.unit
    ).trim()
    return when {
        stats.doneToday -> stringResource(R.string.habit_progress_done, base)
        habit.tracking == HabitTracking.STEP_COUNTER -> stringResource(R.string.habit_progress_auto, base)
        else -> base
    }
}

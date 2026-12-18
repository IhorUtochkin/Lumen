package com.ihor.lumen.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.ihor.lumen.ui.components.sparkPoint
import java.text.NumberFormat
import kotlinx.coroutines.launch

// One habit on the Today list. Tap the card to open it, the camera icon for a photo check-in, the circle to tick it off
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
                // When the text changes ("3 of 8" -> "Done") the new text slides in instead of just jumping
                AnimatedContent(
                    targetState = progressText(item),
                    transitionSpec = {
                        (fadeIn(tween(220, delayMillis = 90)) + slideInVertically { it / 2 }) togetherWith
                            fadeOut(tween(90))
                    },
                    label = "progressText"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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

// The tick button. Most of this is animation: the circle fills, the tick draws itself, the button bounces
// and little sparks fly out. Plus a short vibration, so ticking a habit feels satisfying.
@Composable
private fun CheckButton(done: Boolean, habitName: String, onToggle: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val description = stringResource(R.string.cd_mark_done, habitName)
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        targetValue = if (done) colors.primary else colors.primary.copy(alpha = 0f),
        label = "checkFill"
    )
    val ring by animateColorAsState(if (done) colors.primary else colors.outline, label = "checkRing")
    val tick by animateFloatAsState(
        targetValue = if (done) 1f else 0f,
        animationSpec = tween(durationMillis = if (done) 260 else 120, delayMillis = if (done) 70 else 0),
        label = "checkTick"
    )
    val bounce = remember { Animatable(1f) }
    val sparks = remember { Animatable(1f) }
    val tickColor = colors.onPrimary
    val sparkColors = listOf(colors.primary, colors.tertiary)
    Box(
        modifier = Modifier
            // Keeps the touch area at least 48dp even though the circle itself is 40dp
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            }
            .drawBehind {
                val p = sparks.value
                if (p < 1f) {
                    val unit = 1.dp.toPx()
                    val inner = size.minDimension / 2f + (3f + 10f * p) * unit
                    val outer = inner + 7f * (1f - p) * unit
                    repeat(SPARKS) { index ->
                        drawLine(
                            color = sparkColors[index % 2].copy(alpha = 1f - p),
                            start = sparkPoint(center, index, SPARKS, inner),
                            end = sparkPoint(center, index, SPARKS, outer),
                            strokeWidth = 2.5f * unit,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
            .clip(CircleShape)
            .background(fill)
            .border(2.dp, ring, CircleShape)
            // toggleable + Role.Checkbox so TalkBack reads it as a checkbox (ticked / not ticked)
            .toggleable(value = done, role = Role.Checkbox) { checked ->
                haptics.performHapticFeedback(
                    if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                )
                scope.launch {
                    bounce.snapTo(if (checked) 0.8f else 0.92f)
                    bounce.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
                }
                if (checked) {
                    scope.launch {
                        sparks.snapTo(0f)
                        sparks.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
                    }
                }
                onToggle()
            }
            .semantics { contentDescription = description }
            .drawWithContent {
                drawContent()
                if (tick > 0f) {
                    val path = Path().apply {
                        moveTo(size.width * 0.28f, size.height * 0.52f)
                        lineTo(size.width * 0.44f, size.height * 0.67f)
                        lineTo(size.width * 0.73f, size.height * 0.36f)
                    }
                    val measure = PathMeasure().apply { setPath(path, false) }
                    val drawn = Path()
                    // Only draw part of the tick, so it looks hand-drawn as `tick` animates from 0 to 1
                    measure.getSegment(0f, measure.length * tick, drawn, true)
                    drawPath(
                        path = drawn,
                        color = tickColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
    )
}

private const val SPARKS = 8

// The line under the name: "Done / Not done yet" for simple habits, "3 of 8 glasses" for ones with a target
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

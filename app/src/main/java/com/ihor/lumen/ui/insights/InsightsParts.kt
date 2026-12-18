package com.ihor.lumen.ui.insights

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ihor.lumen.R
import com.ihor.lumen.ui.components.HabitProgressBar
import com.ihor.lumen.ui.components.StatTile
import com.ihor.lumen.ui.components.currentLocale
import com.ihor.lumen.ui.components.drawableRes
import com.ihor.lumen.ui.components.formatNumber
import com.ihor.lumen.ui.components.formatPercent
import com.ihor.lumen.ui.components.rememberPatternFormatter
import java.text.NumberFormat
import java.time.format.TextStyle

@Composable
fun PeriodChips(selected: InsightsPeriod, onSelect: (InsightsPeriod) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        InsightsPeriod.entries.forEach { period ->
            val isSelected = period == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(period) },
                label = { Text(stringResource(period.labelRes)) },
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

@Composable
fun InsightsStats(state: InsightsUiState, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val tile = Modifier
            .weight(1f)
            .fillMaxHeight()
        StatTile(
            icon = R.drawable.ic_check_circle,
            value = state.completion?.let { formatPercent(it) } ?: stringResource(R.string.insights_no_value),
            label = stringResource(R.string.insights_completion),
            modifier = tile
        )
        StatTile(
            icon = R.drawable.ic_local_fire_department,
            value = formatNumber(state.bestStreak),
            label = stringResource(R.string.stat_best_streak),
            modifier = tile
        )
        StatTile(
            icon = R.drawable.ic_photo_camera,
            value = formatNumber(state.checkIns),
            label = stringResource(R.string.insights_check_ins),
            modifier = tile
        )
    }
}

@Composable
fun InsightsChartCard(chart: InsightsChart, compact: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .then(if (compact) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        if (chart is InsightsChart.Days) R.string.insights_chart_days else R.string.insights_chart_months
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                if (chart is InsightsChart.Days) {
                    Text(
                        text = stringResource(R.string.insights_chart_scale, chart.habitCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            BarRow(
                bars = chartBars(chart),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (compact) Modifier.weight(1f) else Modifier.height(CHART_HEIGHT))
            )
        }
    }
}

@Composable
fun ByHabitCard(
    habits: List<HabitInsight>,
    onOpenHabit: (Long) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = if (compact) 12.dp else 16.dp, end = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 4.dp)
        ) {
            Text(
                text = stringResource(R.string.insights_by_habit),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            habits.forEach { item ->
                HabitStatRow(item = item, onClick = { onOpenHabit(item.habit.id) })
            }
        }
    }
}

@Composable
fun insightsMessage(message: InsightsMessage): String = when (message) {
    InsightsMessage.NoHabits -> stringResource(R.string.insights_lumi_no_habits)
    InsightsMessage.GettingStarted -> stringResource(R.string.insights_lumi_getting_started)
    is InsightsMessage.Great -> stringResource(
        when (message.period) {
            InsightsPeriod.WEEK -> R.string.insights_lumi_great_week
            InsightsPeriod.MONTH -> R.string.insights_lumi_great_month
            InsightsPeriod.ALL_TIME -> R.string.insights_lumi_great_all_time
        },
        message.habitName
    )
    is InsightsMessage.Steady -> stringResource(R.string.insights_lumi_steady, message.habitName)
    InsightsMessage.KeepGoing -> stringResource(R.string.insights_lumi_keep_going)
}

@Composable
private fun HabitStatRow(item: HabitInsight, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                onClickLabel = stringResource(R.string.insights_open_habit),
                role = Role.Button,
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(item.habit.icon.drawableRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.habit.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = item.completion?.let { formatPercent(it) } ?: stringResource(R.string.insights_no_value),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            HabitProgressBar(progress = item.completion ?: 0f, modifier = Modifier.height(8.dp))
        }
    }
}

private data class BarSpec(
    val fraction: Float,
    val value: String?,
    val label: String?,
    val highlight: Boolean,
    val empty: Boolean,
    val description: String
)

// Turns the chart data into bars. The week view shows a number on each bar; the month view has ~30 bars,
// so only every 7th day gets a label, otherwise they'd overlap.
@Composable
private fun chartBars(chart: InsightsChart): List<BarSpec> {
    val locale = currentLocale()
    val noValue = stringResource(R.string.insights_no_value)
    return when (chart) {
        is InsightsChart.Days -> {
            val weekView = chart.days.size <= DAYS_IN_WEEK
            val dateFormat = rememberPatternFormatter("EEEEMMMMd")
            val numbers = remember(locale) { NumberFormat.getIntegerInstance(locale) }
            chart.days.map { day ->
                val date = day.date.format(dateFormat)
                BarSpec(
                    fraction = if (chart.habitCount == 0) 0f else day.done.toFloat() / chart.habitCount,
                    value = when {
                        !weekView -> null
                        day.isFuture -> noValue
                        else -> numbers.format(day.done)
                    },
                    label = when {
                        weekView -> day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                        (day.date.dayOfMonth - 1) % DAYS_IN_WEEK == 0 -> numbers.format(day.date.dayOfMonth)
                        else -> null
                    },
                    highlight = day.isToday,
                    empty = day.isFuture,
                    // Each bar gets its own TalkBack description, since a screen reader can't "see" how tall a bar is
                    description = if (day.isFuture) {
                        stringResource(R.string.insights_bar_upcoming, date)
                    } else {
                        stringResource(R.string.insights_bar_day, date, day.done, chart.habitCount)
                    }
                )
            }
        }
        is InsightsChart.Months -> {
            val monthFormat = rememberPatternFormatter("MMMMy")
            chart.months.map { bar ->
                val month = bar.month.format(monthFormat)
                val percent = bar.completion?.let { formatPercent(it) }
                BarSpec(
                    fraction = bar.completion ?: 0f,
                    value = percent ?: noValue,
                    label = bar.month.month.getDisplayName(TextStyle.SHORT, locale),
                    highlight = bar.isCurrent,
                    empty = bar.completion == null,
                    description = if (percent == null) {
                        stringResource(R.string.insights_bar_no_data, month)
                    } else {
                        stringResource(R.string.insights_bar_month, month, percent)
                    }
                )
            }
        }
    }
}

@Composable
private fun BarRow(bars: List<BarSpec>, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.padding(horizontal = 8.dp)) {
        if (bars.isEmpty()) return@BoxWithConstraints
        val barWidth = minOf(MAX_BAR_WIDTH, maxWidth / bars.size * BAR_SHARE)
        val showValues = bars.any { it.value != null }
        val reserved = if (showValues) (LABEL_HEIGHT + BAR_GAP) * 2 else LABEL_HEIGHT + BAR_GAP
        val tallest = (maxHeight - reserved).coerceAtLeast(MIN_BAR_HEIGHT)
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEach { bar ->
                Bar(
                    bar = bar,
                    width = barWidth,
                    tallest = tallest,
                    showValue = showValues,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun Bar(bar: BarSpec, width: Dp, tallest: Dp, showValue: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val target = if (bar.empty) MIN_BAR_HEIGHT else maxOf(MIN_BAR_HEIGHT, tallest * bar.fraction.coerceIn(0f, 1f))
    val height by animateDpAsState(targetValue = target, label = "barHeight")
    val corner = minOf(BAR_CORNER, width / 2)
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = bar.description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BAR_GAP)
    ) {
        if (showValue) {
            Text(
                text = bar.value.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = if (bar.highlight) colors.primary else colors.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(unbounded = true)
            )
        }
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .clip(RoundedCornerShape(topStart = corner, topEnd = corner))
                .background(
                    when {
                        bar.empty -> colors.outlineVariant
                        bar.highlight -> colors.primary
                        else -> colors.primaryContainer
                    }
                )
        )
        Text(
            text = bar.label.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = if (bar.highlight) colors.onSurface else colors.onSurfaceVariant,
            fontWeight = if (bar.highlight) FontWeight.Bold else null,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.wrapContentWidth(unbounded = true)
        )
    }
}

private val InsightsPeriod.labelRes: Int
    @StringRes get() = when (this) {
        InsightsPeriod.WEEK -> R.string.insights_period_week
        InsightsPeriod.MONTH -> R.string.insights_period_month
        InsightsPeriod.ALL_TIME -> R.string.insights_period_all_time
    }

private const val DAYS_IN_WEEK = 7
private const val BAR_SHARE = 0.6f
private val CHART_HEIGHT = 150.dp
private val MAX_BAR_WIDTH = 28.dp
private val MIN_BAR_HEIGHT = 4.dp
private val LABEL_HEIGHT = 16.dp
private val BAR_GAP = 4.dp
private val BAR_CORNER = 8.dp

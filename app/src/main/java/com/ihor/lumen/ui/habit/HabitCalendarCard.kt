package com.ihor.lumen.ui.habit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ihor.lumen.R
import com.ihor.lumen.ui.components.currentLocale
import com.ihor.lumen.ui.components.rememberPatternFormatter
import com.ihor.lumen.ui.components.weekStartingOn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

// Month calendar on the habit detail screen. Each day is coloured by its DayStatus (done, missed, today ...)
@Composable
fun HabitCalendarCard(
    calendar: CalendarMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val locale = currentLocale()
    val week = remember(locale) { weekStartingOn(locale) }
    val monthTitle = calendar.month.format(rememberPatternFormatter("MMMMyyyy"))
    val cellSize = if (compact) 32.dp else 40.dp
    // Build the grid: empty cells before the 1st so it lines up under the right weekday, then pad the end to full weeks
    val weeks = remember(calendar.month, week) {
        val leading = week.indexOf(calendar.month.atDay(1).dayOfWeek)
        val dates = List<LocalDate?>(leading) { null } +
            (1..calendar.month.lengthOfMonth()).map { calendar.month.atDay(it) }
        (dates + List((7 - dates.size % 7) % 7) { null }).chunked(7)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            heading()
                            // TalkBack announces the new month when you press the arrows
                            liveRegion = LiveRegionMode.Polite
                        }
                )
                IconButton(
                    onClick = onPreviousMonth,
                    enabled = calendar.canGoBack,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_left),
                        contentDescription = stringResource(R.string.cd_previous_month)
                    )
                }
                IconButton(
                    onClick = onNextMonth,
                    enabled = calendar.canGoForward,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = stringResource(R.string.cd_next_month)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {},
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                week.forEach { day ->
                    Box(Modifier.width(cellSize), contentAlignment = Alignment.Center) {
                        Text(
                            text = day.getDisplayName(TextStyle.NARROW, locale),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            weeks.forEach { dates ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dates.forEach { date ->
                        if (date == null) {
                            Spacer(Modifier.size(cellSize))
                        } else {
                            CalendarDay(
                                date = date,
                                status = calendar.days.getValue(date),
                                size = cellSize
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(date: LocalDate, status: DayStatus, size: Dp) {
    val colors = MaterialTheme.colorScheme
    val locale = currentLocale()
    val longDate = remember(date, locale) {
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
    }
    val description = when (status) {
        DayStatus.DONE -> stringResource(R.string.calendar_day_done, longDate)
        DayStatus.MISSED -> stringResource(R.string.calendar_day_missed, longDate)
        DayStatus.TODAY -> stringResource(R.string.calendar_day_today, longDate)
        DayStatus.UPCOMING, DayStatus.OFF -> longDate
    }
    val shape = when (status) {
        DayStatus.DONE -> Modifier.background(colors.primary)
        DayStatus.TODAY -> Modifier.border(2.dp, colors.primary, CircleShape)
        DayStatus.MISSED -> Modifier.background(colors.surfaceContainerHighest)
        DayStatus.UPCOMING, DayStatus.OFF -> Modifier
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(shape)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = when (status) {
                DayStatus.DONE -> colors.onPrimary
                DayStatus.TODAY -> colors.primary
                DayStatus.MISSED, DayStatus.OFF -> colors.onSurfaceVariant
                DayStatus.UPCOMING -> colors.outline
            },
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

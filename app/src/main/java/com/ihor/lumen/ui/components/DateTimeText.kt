package com.ihor.lumen.ui.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

// Weekdays in the order the phone's region uses (Monday first in Ireland, Sunday first in the US)
fun weekStartingOn(locale: Locale): List<DayOfWeek> {
    val first = WeekFields.of(locale).firstDayOfWeek
    return List(7) { first.plus(it.toLong()) }
}

// "Skeleton" patterns let Android put day, month and year in the right order for each language
@Composable
fun rememberPatternFormatter(skeleton: String): DateTimeFormatter {
    val locale = currentLocale()
    return remember(locale, skeleton) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
}

// 20:00 or 8:00 PM, depending on the phone's setting
@Composable
fun formatTime(time: LocalTime): String {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    return time.format(rememberPatternFormatter(if (is24Hour) "Hm" else "hm"))
}

@Composable
fun formatNumber(value: Number): String {
    val locale = currentLocale()
    val format = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    return format.format(value)
}

@Composable
fun formatPercent(fraction: Float): String {
    val locale = currentLocale()
    val format = remember(locale) { NumberFormat.getPercentInstance(locale) }
    return format.format(fraction)
}

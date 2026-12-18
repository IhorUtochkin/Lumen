package com.ihor.lumen.ui.habit

import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitStats
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

data class HabitDetailUiState(
    val isLoading: Boolean = true,
    val isGone: Boolean = false,
    val habit: Habit? = null,
    val stats: HabitStats = HabitStats(
        todayAmount = 0,
        doneToday = false,
        currentStreak = 0,
        bestStreak = 0,
        completionRate = 0f
    ),
    val recentCheckIns: List<CheckIn> = emptyList(),
    val today: LocalDate? = null,
    val calendar: CalendarMonth? = null,
    val reminderTime: LocalTime = LocalTime.of(20, 0)
)

// How each calendar day is coloured. OFF = not scheduled that day, or before the habit existed
enum class DayStatus { DONE, TODAY, MISSED, UPCOMING, OFF }

data class CalendarMonth(
    val month: YearMonth,
    val days: Map<LocalDate, DayStatus>,
    val canGoBack: Boolean,
    val canGoForward: Boolean
)

object HabitCalendar {

    fun startDate(habit: Habit, checkIns: List<CheckIn>): LocalDate {
        val firstCheckIn = checkIns.minOfOrNull { it.date }
        return if (firstCheckIn != null && firstCheckIn.isBefore(habit.createdOn)) firstCheckIn else habit.createdOn
    }

    fun status(
        date: LocalDate,
        today: LocalDate,
        habit: Habit,
        doneDates: Set<LocalDate>,
        start: LocalDate
    ): DayStatus = when {
        date in doneDates -> DayStatus.DONE
        date == today -> DayStatus.TODAY
        date.isAfter(today) -> DayStatus.UPCOMING
        date.isBefore(start) || !habit.isScheduledOn(date) -> DayStatus.OFF
        else -> DayStatus.MISSED
    }

    // Keeps the month between the habit's first month and this month, so you can't scroll back before
    // the habit existed or into the future
    fun month(
        requested: YearMonth,
        today: LocalDate,
        habit: Habit,
        doneDates: Set<LocalDate>,
        start: LocalDate
    ): CalendarMonth {
        val first = YearMonth.from(start)
        val last = YearMonth.from(today)
        val shown = minOf(maxOf(requested, first), last)
        val days = (1..shown.lengthOfMonth()).associate { day ->
            val date = shown.atDay(day)
            date to status(date, today, habit, doneDates, start)
        }
        return CalendarMonth(
            month = shown,
            days = days,
            canGoBack = shown.isAfter(first),
            canGoForward = shown.isBefore(last)
        )
    }
}

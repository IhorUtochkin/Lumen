package com.ihor.lumen.ui.insights

import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.ui.components.MascotMood
import java.time.LocalDate
import java.time.YearMonth

enum class InsightsPeriod { WEEK, MONTH, ALL_TIME }

data class InsightsUiState(
    val isLoading: Boolean = true,
    val period: InsightsPeriod = InsightsPeriod.WEEK,
    val hasHabits: Boolean = false,
    val completion: Float? = null,
    val bestStreak: Int = 0,
    val checkIns: Int = 0,
    val chart: InsightsChart = InsightsChart.Days(days = emptyList(), habitCount = 0),
    val mood: MascotMood = MascotMood.HAPPY,
    val message: InsightsMessage = InsightsMessage.NoHabits,
    val habits: List<HabitInsight> = emptyList()
)

// Two kinds of chart depending on the period, the screen checks which one it got with `when`
sealed interface InsightsChart {
    data class Days(val days: List<DayBar>, val habitCount: Int) : InsightsChart
    data class Months(val months: List<MonthBar>) : InsightsChart
}

data class DayBar(
    val date: LocalDate,
    val done: Int,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class MonthBar(
    val month: YearMonth,
    val completion: Float?,
    val isCurrent: Boolean
)

data class HabitInsight(
    val habit: Habit,
    val completion: Float?
)

sealed interface InsightsMessage {
    data object NoHabits : InsightsMessage
    data object GettingStarted : InsightsMessage
    data class Great(val period: InsightsPeriod, val habitName: String) : InsightsMessage
    data class Steady(val habitName: String) : InsightsMessage
    data object KeepGoing : InsightsMessage
}

package com.ihor.lumen.data.model

import java.time.LocalDate

// Not saved anywhere, HabitStatsCalculator works these out every time the data changes
data class HabitStats(
    val todayAmount: Int,
    val doneToday: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val completionRate: Float
)

data class HabitWithStats(
    val habit: Habit,
    val stats: HabitStats
)

// Everything Insights needs for one habit: the amount and the number of check-ins for each day
data class HabitHistory(
    val habit: Habit,
    val amountsByDate: Map<LocalDate, Int>,
    val checkInsByDate: Map<LocalDate, Int>
)

data class HabitDetail(
    val habit: Habit,
    val checkIns: List<CheckIn>,
    val stats: HabitStats,
    val doneDates: Set<LocalDate>
)

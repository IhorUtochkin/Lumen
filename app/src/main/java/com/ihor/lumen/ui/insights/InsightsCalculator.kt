package com.ihor.lumen.ui.insights

import com.ihor.lumen.data.HabitStatsCalculator
import com.ihor.lumen.data.model.HabitHistory
import com.ihor.lumen.ui.components.MascotMood
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

object InsightsCalculator {

    const val MONTHS_SHOWN = 6L
    const val GREAT_COMPLETION = 0.8f
    const val STEADY_COMPLETION = 0.5f

    fun calculate(
        histories: List<HabitHistory>,
        period: InsightsPeriod,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek
    ): InsightsUiState {
        if (histories.isEmpty()) return InsightsUiState(isLoading = false, period = period)

        val tracked = histories.map { Tracked(it, HabitStatsCalculator.startDate(it.habit, it.amountsByDate)) }
        val span = span(period, today, firstDayOfWeek, tracked.minOf { it.start })
        val habits = tracked
            .map { HabitInsight(it.history.habit, it.tally(span, today).rate) }
            .sortedWith(
                compareByDescending<HabitInsight> { it.completion ?: -1f }
                    .thenBy { it.habit.name.lowercase() }
            )
        val completion = tracked.map { it.tally(span, today) }.fold(Tally.EMPTY, Tally::plus).rate
        val countedUntil = minOf(span.end, today)
        val message = message(period, completion, habits)
        return InsightsUiState(
            isLoading = false,
            period = period,
            hasHabits = true,
            completion = completion,
            bestStreak = histories.maxOf {
                HabitStatsCalculator.calculate(it.habit, it.amountsByDate, today).bestStreak
            },
            checkIns = histories.sumOf { history ->
                history.checkInsByDate
                    .filterKeys { !it.isBefore(span.start) && !it.isAfter(countedUntil) }
                    .values
                    .sum()
            },
            chart = chart(period, span, today, tracked),
            mood = if (message is InsightsMessage.Great) MascotMood.GLOWING else MascotMood.HAPPY,
            message = message,
            habits = habits
        )
    }

    private fun span(period: InsightsPeriod, today: LocalDate, firstDayOfWeek: DayOfWeek, firstStart: LocalDate) =
        when (period) {
            InsightsPeriod.WEEK -> {
                val start = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
                Span(start, start.plusDays(6))
            }
            InsightsPeriod.MONTH -> YearMonth.from(today).let { Span(it.atDay(1), it.atEndOfMonth()) }
            InsightsPeriod.ALL_TIME -> Span(minOf(firstStart, today), today)
        }

    private fun chart(period: InsightsPeriod, span: Span, today: LocalDate, tracked: List<Tracked>): InsightsChart =
        if (period == InsightsPeriod.ALL_TIME) {
            val current = YearMonth.from(today)
            val first = maxOf(YearMonth.from(span.start), current.minusMonths(MONTHS_SHOWN - 1))
            val months = generateSequence(first) { it.plusMonths(1) }.takeWhile { it <= current }
            InsightsChart.Months(
                months.map { month ->
                    val monthSpan = Span(month.atDay(1), month.atEndOfMonth())
                    MonthBar(
                        month = month,
                        completion = tracked.map { it.tally(monthSpan, today) }.fold(Tally.EMPTY, Tally::plus).rate,
                        isCurrent = month == current
                    )
                }.toList()
            )
        } else {
            InsightsChart.Days(
                days = span.days().map { day ->
                    DayBar(
                        date = day,
                        done = tracked.count { it.isDone(day) },
                        isToday = day == today,
                        isFuture = day.isAfter(today)
                    )
                }.toList(),
                habitCount = tracked.size
            )
        }

    private fun message(period: InsightsPeriod, completion: Float?, habits: List<HabitInsight>): InsightsMessage {
        val rated = habits.filter { it.completion != null }
        return when {
            completion == null -> InsightsMessage.GettingStarted
            completion >= GREAT_COMPLETION -> InsightsMessage.Great(period, rated.first().habit.name)
            completion >= STEADY_COMPLETION -> InsightsMessage.Steady(rated.last().habit.name)
            else -> InsightsMessage.KeepGoing
        }
    }

    private class Tracked(val history: HabitHistory, val start: LocalDate) {

        fun isDone(day: LocalDate): Boolean =
            HabitStatsCalculator.isDone(history.habit, history.amountsByDate[day] ?: 0)

        fun tally(span: Span, today: LocalDate): Tally {
            var done = 0
            var counted = 0
            Span(maxOf(span.start, start), minOf(span.end, today)).days().forEach { day ->
                if (history.habit.isScheduledOn(day)) {
                    val isDone = isDone(day)
                    if (isDone || day.isBefore(today)) {
                        counted++
                        if (isDone) done++
                    }
                }
            }
            return Tally(done, counted)
        }
    }

    private data class Span(val start: LocalDate, val end: LocalDate) {
        fun days(): Sequence<LocalDate> =
            generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }
    }

    private data class Tally(val done: Int, val counted: Int) {
        val rate: Float? get() = if (counted == 0) null else done.toFloat() / counted

        operator fun plus(other: Tally) = Tally(done + other.done, counted + other.counted)

        companion object {
            val EMPTY = Tally(0, 0)
        }
    }
}

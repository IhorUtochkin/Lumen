package com.ihor.lumen.data

import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitStats
import java.time.LocalDate

// Works out streaks and completion % from the daily totals. Plain Kotlin, no Android stuff,
// which makes it easy to unit test (HabitStatsCalculatorTest).
object HabitStatsCalculator {

    const val COMPLETION_WINDOW_DAYS = 30L

    fun calculate(habit: Habit, amountsByDate: Map<LocalDate, Int>, today: LocalDate): HabitStats {
        val progress = Progress(habit, amountsByDate)
        val start = startDate(habit, amountsByDate)
        val todayAmount = amountsByDate[today] ?: 0
        return HabitStats(
            todayAmount = todayAmount,
            doneToday = progress.isDone(today),
            currentStreak = currentStreak(progress, start, today),
            bestStreak = bestStreak(progress, start, today),
            completionRate = completionRate(progress, start, today)
        )
    }

    fun doneDates(habit: Habit, amountsByDate: Map<LocalDate, Int>): Set<LocalDate> {
        val progress = Progress(habit, amountsByDate)
        return amountsByDate.keys.filter { progress.isDone(it) }.toSet()
    }

    // Walk backwards from today. If today isn't done yet we start from yesterday, because an
    // unfinished today shouldn't break your streak until the day is actually over.
    private fun currentStreak(progress: Progress, start: LocalDate, today: LocalDate): Int {
        var day = if (progress.isDone(today)) today else today.minusDays(1)
        var streak = 0
        while (!day.isBefore(start)) {
            // Days the habit isn't scheduled (e.g. weekends) are skipped, they don't count for or against you
            if (progress.isScheduled(day)) {
                if (progress.isDone(day)) streak++ else break
            }
            day = day.minusDays(1)
        }
        return streak
    }

    private fun bestStreak(progress: Progress, start: LocalDate, today: LocalDate): Int {
        var best = 0
        var run = 0
        var day = start
        while (!day.isAfter(today)) {
            if (progress.isScheduled(day)) {
                if (progress.isDone(day)) {
                    run++
                    if (run > best) best = run
                } else if (day.isBefore(today)) {
                    run = 0
                }
            }
            day = day.plusDays(1)
        }
        return best
    }

    // % of scheduled days done in the last 30 days (or since the habit started, if that's later).
    // Today only counts once it's done, so the % doesn't drop every morning.
    private fun completionRate(progress: Progress, start: LocalDate, today: LocalDate): Float {
        val windowStart = today.minusDays(COMPLETION_WINDOW_DAYS - 1)
        var day = if (start.isAfter(windowStart)) start else windowStart
        var scheduled = 0
        var done = 0
        while (!day.isAfter(today)) {
            if (progress.isScheduled(day)) {
                val isDone = progress.isDone(day)
                if (isDone || day.isBefore(today)) {
                    scheduled++
                    if (isDone) done++
                }
            }
            day = day.plusDays(1)
        }
        return if (scheduled == 0) 0f else done.toFloat() / scheduled
    }

    // coerceAtLeast(1) so a target of 0 can't count as "done" without any check-ins
    fun isDone(habit: Habit, amount: Int): Boolean = amount >= habit.dailyTarget.coerceAtLeast(1)

    // Normally the day the habit was created, but older check-ins (e.g. imported or demo data) can push it earlier
    fun startDate(habit: Habit, amountsByDate: Map<LocalDate, Int>): LocalDate {
        val firstCheckIn = amountsByDate.keys.minByOrNull { it.toEpochDay() }
        return if (firstCheckIn != null && firstCheckIn.isBefore(habit.createdOn)) {
            firstCheckIn
        } else {
            habit.createdOn
        }
    }

    private class Progress(private val habit: Habit, private val amountsByDate: Map<LocalDate, Int>) {

        fun isDone(day: LocalDate): Boolean = HabitStatsCalculator.isDone(habit, amountsByDate[day] ?: 0)

        fun isScheduled(day: LocalDate): Boolean = habit.isScheduledOn(day)
    }
}

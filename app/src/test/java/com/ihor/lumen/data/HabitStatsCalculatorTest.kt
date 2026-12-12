package com.ihor.lumen.data

import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HabitStatsCalculatorTest {

    private val today = LocalDate.of(2026, 12, 12)

    private fun habit(
        target: Int = 8,
        createdOn: LocalDate = today.minusDays(60),
        repeatDays: Set<DayOfWeek> = DayOfWeek.entries.toSet()
    ) = Habit(
        id = 1,
        name = "Drink water",
        icon = HabitIcon.WATER,
        category = HabitCategory.HEALTH,
        dailyTarget = target,
        unit = "glasses",
        repeatDays = repeatDays,
        createdOn = createdOn
    )

    private fun doneOn(vararg daysAgo: Long, amount: Int = 8): Map<LocalDate, Int> =
        daysAgo.associate { today.minusDays(it) to amount }

    @Test
    fun noCheckIns_givesEmptyStats() {
        val stats = HabitStatsCalculator.calculate(habit(), emptyMap(), today)

        assertEquals(0, stats.todayAmount)
        assertFalse(stats.doneToday)
        assertEquals(0, stats.currentStreak)
        assertEquals(0, stats.bestStreak)
        assertEquals(0f, stats.completionRate, 0.0001f)
    }

    @Test
    fun todayNotDoneYet_keepsStreakFromYesterday() {
        val stats = HabitStatsCalculator.calculate(habit(), doneOn(1, 2, 3), today)

        assertFalse(stats.doneToday)
        assertEquals(3, stats.currentStreak)
    }

    @Test
    fun todayDone_countsToday() {
        val stats = HabitStatsCalculator.calculate(habit(), doneOn(0, 1), today)

        assertTrue(stats.doneToday)
        assertEquals(2, stats.currentStreak)
    }

    @Test
    fun missedDay_breaksCurrentStreakButKeepsBest() {
        val stats = HabitStatsCalculator.calculate(habit(), doneOn(1, 2, 4, 5, 6), today)

        assertEquals(2, stats.currentStreak)
        assertEquals(3, stats.bestStreak)
    }

    @Test
    fun amountBelowTarget_isNotDone() {
        val amounts = doneOn(1) + (today to 6)

        val stats = HabitStatsCalculator.calculate(habit(), amounts, today)

        assertEquals(6, stats.todayAmount)
        assertFalse(stats.doneToday)
        assertEquals(1, stats.currentStreak)
    }

    @Test
    fun unscheduledDays_doNotBreakStreak() {
        val weekdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY
        )
        val monday = LocalDate.of(2026, 12, 14)
        val amounts = mapOf(
            LocalDate.of(2026, 12, 10) to 8,
            LocalDate.of(2026, 12, 11) to 8
        )

        val stats = HabitStatsCalculator.calculate(habit(repeatDays = weekdays), amounts, monday)

        assertEquals(2, stats.currentStreak)
    }

    @Test
    fun completionRate_countsLast30DaysAndSkipsOpenToday() {
        val done = (1L..29L).filterNot { it == 5L || it == 10L }.toLongArray()

        val stats = HabitStatsCalculator.calculate(habit(), doneOn(*done), today)

        assertEquals(27f / 29f, stats.completionRate, 0.0001f)
    }

    @Test
    fun completionRate_onlyCountsDaysSinceCreation() {
        val stats = HabitStatsCalculator.calculate(
            habit(createdOn = today.minusDays(3)),
            doneOn(0, 1, 2),
            today
        )

        assertEquals(3f / 4f, stats.completionRate, 0.0001f)
    }

    @Test
    fun doneDates_returnsOnlyDaysThatMetTarget() {
        val amounts = mapOf(
            today to 8,
            today.minusDays(1) to 3,
            today.minusDays(2) to 10
        )

        val dates = HabitStatsCalculator.doneDates(habit(), amounts)

        assertEquals(setOf(today, today.minusDays(2)), dates)
    }
}

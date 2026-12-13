package com.ihor.lumen.ui.insights

import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitHistory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.ui.components.MascotMood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class InsightsCalculatorTest {

    private val today = LocalDate.of(2026, 12, 12)

    @Test
    fun noHabits_givesEmptyInsights() {
        val state = calculate()

        assertFalse(state.isLoading)
        assertFalse(state.hasHabits)
        assertNull(state.completion)
        assertEquals(InsightsMessage.NoHabits, state.message)
    }

    @Test
    fun week_startsOnTheLocaleFirstDay() {
        val water = history(habit(1))

        val mondayWeek = days(calculate(water, firstDayOfWeek = DayOfWeek.MONDAY))
        val sundayWeek = days(calculate(water, firstDayOfWeek = DayOfWeek.SUNDAY))

        assertEquals(LocalDate.of(2026, 12, 7), mondayWeek.first().date)
        assertEquals(LocalDate.of(2026, 12, 13), mondayWeek.last().date)
        assertEquals(LocalDate.of(2026, 12, 6), sundayWeek.first().date)
        assertEquals(today, sundayWeek.last().date)
        assertEquals(listOf(false, false, false, false, false, true, false), mondayWeek.map { it.isToday })
        assertEquals(listOf(false, false, false, false, false, false, true), mondayWeek.map { it.isFuture })
    }

    @Test
    fun week_countsHabitsDonePerDay() {
        val chart = calculate(
            history(habit(1), 0, 1),
            history(habit(2), 1)
        ).chart as InsightsChart.Days

        assertEquals(2, chart.habitCount)
        assertEquals(listOf(0, 0, 0, 0, 2, 1, 0), chart.days.map { it.done })
    }

    @Test
    fun completion_countsTodayOnlyOnceItIsDone() {
        val notYet = calculate(history(habit(1), 1, 2))
        val doneToday = calculate(history(habit(1), 0, 1, 2))

        assertEquals(2f / 5, notYet.completion!!, DELTA)
        assertEquals(3f / 6, doneToday.completion!!, DELTA)
    }

    @Test
    fun completion_skipsUnscheduledDaysAndDaysBeforeTheStart() {
        val gym = habit(
            id = 1,
            createdOn = LocalDate.of(2026, 12, 9),
            repeatDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        )

        val state = calculate(history(gym, 1))

        assertEquals(0.5f, state.completion!!, DELTA)
    }

    @Test
    fun completion_isEmptyBeforeAnythingIsDue() {
        val state = calculate(history(habit(1, createdOn = today)))

        assertTrue(state.hasHabits)
        assertNull(state.completion)
        assertNull(state.habits.single().completion)
        assertEquals(InsightsMessage.GettingStarted, state.message)
    }

    @Test
    fun checkIns_countOnlyThePeriod() {
        val water = HabitHistory(
            habit = habit(1),
            amountsByDate = emptyMap(),
            checkInsByDate = mapOf(today to 2, today.minusDays(3) to 1, today.minusDays(20) to 4)
        )

        assertEquals(3, calculate(water, period = InsightsPeriod.WEEK).checkIns)
        assertEquals(3, calculate(water, period = InsightsPeriod.MONTH).checkIns)
        assertEquals(7, calculate(water, period = InsightsPeriod.ALL_TIME).checkIns)
    }

    @Test
    fun bestStreak_isTheLongestAcrossHabits() {
        val state = calculate(
            history(habit(1), 1, 2, 3),
            history(habit(2), 10, 11, 12, 13, 14)
        )

        assertEquals(5, state.bestStreak)
    }

    @Test
    fun byHabit_sortsByCompletionWithNewHabitsLast() {
        val state = calculate(
            history(habit(1, name = "Walk"), 1, 2, 3, 4),
            history(habit(2, name = "Sleep", createdOn = today)),
            history(habit(3, name = "Read"), 1, 2, 3, 4, 5)
        )

        assertEquals(listOf("Read", "Walk", "Sleep"), state.habits.map { it.habit.name })
        assertEquals(1f, state.habits[0].completion!!, DELTA)
        assertEquals(0.8f, state.habits[1].completion!!, DELTA)
        assertNull(state.habits[2].completion)
    }

    @Test
    fun month_chartsEveryDayOfTheMonth() {
        val days = days(calculate(history(habit(1), 0), period = InsightsPeriod.MONTH))

        assertEquals(31, days.size)
        assertEquals(LocalDate.of(2026, 12, 1), days.first().date)
        assertEquals(LocalDate.of(2026, 12, 31), days.last().date)
        assertEquals(19, days.count { it.isFuture })
        assertEquals(1, days.single { it.isToday }.done)
    }

    @Test
    fun allTime_chartsMonthsSinceTheStart() {
        val november = (12L..40L).toList().toLongArray()
        val chart = calculate(
            history(habit(1, createdOn = LocalDate.of(2026, 11, 2)), *november),
            period = InsightsPeriod.ALL_TIME
        ).chart as InsightsChart.Months

        assertEquals(listOf(YearMonth.of(2026, 11), YearMonth.of(2026, 12)), chart.months.map { it.month })
        assertEquals(1f, chart.months[0].completion!!, DELTA)
        assertEquals(0f, chart.months[1].completion!!, DELTA)
        assertEquals(listOf(false, true), chart.months.map { it.isCurrent })
    }

    @Test
    fun allTime_chartsAtMostSixMonths() {
        val chart = calculate(
            history(habit(1, createdOn = today.minusDays(300))),
            period = InsightsPeriod.ALL_TIME
        ).chart as InsightsChart.Months

        assertEquals(6, chart.months.size)
        assertEquals(YearMonth.of(2026, 7), chart.months.first().month)
        assertEquals(YearMonth.of(2026, 12), chart.months.last().month)
    }

    @Test
    fun message_cheersTheBestHabitWhenTheWeekIsGreat() {
        val state = calculate(
            history(habit(1, name = "Read"), 1, 2, 3, 4, 5),
            history(habit(2, name = "Walk"), 1, 2, 3, 4)
        )

        assertEquals(InsightsMessage.Great(InsightsPeriod.WEEK, "Read"), state.message)
        assertEquals(MascotMood.GLOWING, state.mood)
    }

    @Test
    fun message_nudgesTheWeakestHabitWhenProgressIsSteady() {
        val state = calculate(
            history(habit(1, name = "Read"), 1, 2, 3, 4, 5),
            history(habit(2, name = "Walk"), 1)
        )

        assertEquals(InsightsMessage.Steady("Walk"), state.message)
        assertEquals(MascotMood.HAPPY, state.mood)
    }

    @Test
    fun message_encouragesWhenCompletionIsLow() {
        val state = calculate(history(habit(1), 1))

        assertEquals(InsightsMessage.KeepGoing, state.message)
        assertEquals(MascotMood.HAPPY, state.mood)
    }

    private fun calculate(
        vararg histories: HabitHistory,
        period: InsightsPeriod = InsightsPeriod.WEEK,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY
    ) = InsightsCalculator.calculate(histories.toList(), period, today, firstDayOfWeek)

    private fun days(state: InsightsUiState): List<DayBar> = (state.chart as InsightsChart.Days).days

    private fun habit(
        id: Long,
        name: String = "Habit $id",
        createdOn: LocalDate = today.minusDays(60),
        repeatDays: Set<DayOfWeek> = DayOfWeek.entries.toSet()
    ) = Habit(
        id = id,
        name = name,
        icon = HabitIcon.READING,
        category = HabitCategory.MIND,
        dailyTarget = 2,
        unit = "times",
        repeatDays = repeatDays,
        createdOn = createdOn
    )

    private fun history(habit: Habit, vararg doneDaysAgo: Long): HabitHistory {
        val dates = doneDaysAgo.map { today.minusDays(it) }
        return HabitHistory(
            habit = habit,
            amountsByDate = dates.associateWith { habit.dailyTarget },
            checkInsByDate = dates.associateWith { 1 }
        )
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}

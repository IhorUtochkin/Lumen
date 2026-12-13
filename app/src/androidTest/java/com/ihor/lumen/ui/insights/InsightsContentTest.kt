package com.ihor.lumen.ui.insights

import android.text.format.DateFormat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.ihor.lumen.R
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.ui.components.MascotMood
import com.ihor.lumen.ui.theme.LumenTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class InsightsContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val today = LocalDate.of(2026, 12, 12)
    private val reading = habit(id = 1, name = "Read 10 pages")
    private val walking = habit(id = 2, name = "Walk")
    private val weekStart = today.minusDays(5)
    private val state = InsightsUiState(
        isLoading = false,
        period = InsightsPeriod.WEEK,
        hasHabits = true,
        completion = 0.82f,
        bestStreak = 13,
        checkIns = 41,
        chart = InsightsChart.Days(
            days = List(7) { index ->
                val date = weekStart.plusDays(index.toLong())
                DayBar(date = date, done = if (index < 6) 2 else 0, isToday = date == today, isFuture = date > today)
            },
            habitCount = 2
        ),
        mood = MascotMood.GLOWING,
        message = InsightsMessage.Great(InsightsPeriod.WEEK, "Read 10 pages"),
        habits = listOf(HabitInsight(reading, 1f), HabitInsight(walking, 0.5f))
    )

    @Test
    fun showsTheStatsChartAndMessage() {
        show(state)

        composeTestRule.onNodeWithText(percent(0.82f)).assertIsDisplayed()
        composeTestRule.onNodeWithText("13").assertIsDisplayed()
        composeTestRule.onNodeWithText("41").assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.insights_chart_days)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.insights_chart_scale, 2)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.insights_lumi_great_week, "Read 10 pages"))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun chartBarsDescribeEachDay() {
        show(state)

        composeTestRule.onNodeWithContentDescription(
            context.getString(R.string.insights_bar_day, format(today, "EEEEMMMMd"), 2, 2)
        ).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(
            context.getString(R.string.insights_bar_upcoming, format(today.plusDays(1), "EEEEMMMMd"))
        ).assertIsDisplayed()
    }

    @Test
    fun selectedPeriodIsMarkedAndChipsReportClicks() {
        var selected: InsightsPeriod? = null
        show(state, onSelectPeriod = { selected = it })

        composeTestRule.onNodeWithText(context.getString(R.string.insights_period_week)).assertIsSelected()
        composeTestRule.onNodeWithText(context.getString(R.string.insights_period_month)).performClick()

        assertEquals(InsightsPeriod.MONTH, selected)
    }

    @Test
    fun habitRowsShowCompletionAndOpenTheHabit() {
        var opened: Long? = null
        show(state, onOpenHabit = { opened = it })

        composeTestRule.onNodeWithText("Walk").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(percent(0.5f)).assertIsDisplayed()
        composeTestRule.onNodeWithText("Walk").performClick()

        assertEquals(2L, opened)
    }

    @Test
    fun allTimeShowsMonthlyCompletion() {
        show(
            state.copy(
                period = InsightsPeriod.ALL_TIME,
                chart = InsightsChart.Months(
                    listOf(
                        MonthBar(YearMonth.of(2026, 11), completion = 0.9f, isCurrent = false),
                        MonthBar(YearMonth.of(2026, 12), completion = 0.75f, isCurrent = true)
                    )
                )
            )
        )

        composeTestRule.onNodeWithText(context.getString(R.string.insights_chart_months)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(
            context.getString(R.string.insights_bar_month, format(LocalDate.of(2026, 12, 1), "MMMMy"), percent(0.75f))
        ).assertIsDisplayed()
    }

    @Test
    fun noHabitsShowsTheEmptyState() {
        show(InsightsUiState(isLoading = false))

        composeTestRule.onNodeWithText(context.getString(R.string.insights_empty_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.insights_lumi_no_habits)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.insights_period_week)).assertDoesNotExist()
    }

    private fun show(
        state: InsightsUiState,
        onSelectPeriod: (InsightsPeriod) -> Unit = {},
        onOpenHabit: (Long) -> Unit = {}
    ) {
        composeTestRule.setContent {
            LumenTheme {
                InsightsContent(state = state, onSelectPeriod = onSelectPeriod, onOpenHabit = onOpenHabit)
            }
        }
    }

    private val locale = context.resources.configuration.locales[0]

    private fun percent(value: Float): String = NumberFormat.getPercentInstance(locale).format(value)

    private fun format(date: LocalDate, skeleton: String): String =
        date.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))

    private fun habit(id: Long, name: String) = Habit(
        id = id,
        name = name,
        icon = HabitIcon.READING,
        category = HabitCategory.MIND,
        dailyTarget = 1,
        unit = "times",
        createdOn = today.minusDays(30)
    )
}

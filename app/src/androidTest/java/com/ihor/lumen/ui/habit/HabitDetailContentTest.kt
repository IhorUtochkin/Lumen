package com.ihor.lumen.ui.habit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.ihor.lumen.R
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.HabitStats
import com.ihor.lumen.data.model.Mood
import com.ihor.lumen.ui.theme.LumenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class HabitDetailContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val today = LocalDate.of(2026, 3, 11)
    private val habit = Habit(
        id = 1,
        name = "Drink water",
        icon = HabitIcon.WATER,
        category = HabitCategory.HEALTH,
        dailyTarget = 8,
        unit = "glasses",
        createdOn = LocalDate.of(2026, 1, 20)
    )
    private val state = HabitDetailUiState(
        isLoading = false,
        habit = habit,
        stats = HabitStats(
            todayAmount = 6,
            doneToday = false,
            currentStreak = 12,
            bestStreak = 21,
            completionRate = 0.86f
        ),
        recentCheckIns = listOf(
            CheckIn(
                id = 1,
                habitId = 1,
                date = today.minusDays(1),
                loggedAt = today.minusDays(1).atTime(21, 5).atZone(ZoneId.systemDefault()).toInstant(),
                amount = 8,
                mood = Mood.GREAT,
                note = "Felt great",
                photoPath = "photo.jpg"
            )
        ),
        today = today,
        calendar = HabitCalendar.month(
            requested = YearMonth.from(today),
            today = today,
            habit = habit,
            doneDates = setOf(today.minusDays(1)),
            start = habit.createdOn
        )
    )

    @Test
    fun showsTheHabitSummaryAndStats() {
        show(state)

        composeTestRule.onNodeWithText("Drink water").assertIsDisplayed()
        composeTestRule.onNodeWithText("8 glasses a day").assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.detail_every_day), substring = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.category_health)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.stat_current_streak), substring = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("21", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("86%", substring = true).assertIsDisplayed()
    }

    @Test
    fun showsRecentCheckInsWithNoteAndMood() {
        show(state)

        composeTestRule.onNodeWithText("Felt great", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Yesterday", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.mood_great), substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun checkInAfterTheTargetIsShownAsExtra() {
        val extra = state.recentCheckIns.single().copy(id = 2, amount = 0, note = null)
        show(state.copy(recentCheckIns = listOf(extra)))

        composeTestRule.onNodeWithText(context.getString(R.string.check_in_extra))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun noCheckInsShowsAHint() {
        show(state.copy(recentCheckIns = emptyList()))

        composeTestRule.onNodeWithText(context.getString(R.string.detail_no_check_ins))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun deleteAsksFirstAndCancelKeepsTheHabit() {
        var deleted = false
        show(state, onDelete = { deleted = true })

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_delete)).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.delete_title, "Drink water")).assertIsDisplayed()
        composeTestRule.onNodeWithText("12-day streak", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.action_cancel)).performClick()

        composeTestRule.onNodeWithText(context.getString(R.string.delete_title, "Drink water")).assertDoesNotExist()
        assertEquals(false, deleted)
    }

    @Test
    fun confirmingDeleteIsReported() {
        var deleted = false
        show(state, onDelete = { deleted = true })

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_delete)).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.action_delete)).performClick()

        assertTrue(deleted)
        composeTestRule.onNodeWithText(context.getString(R.string.delete_title, "Drink water")).assertDoesNotExist()
    }

    @Test
    fun actionsAreReported() {
        var edited = false
        var checkedIn = false
        var back = false
        show(
            state,
            onEdit = { edited = true },
            onCheckIn = { checkedIn = true },
            onBack = { back = true }
        )

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_edit)).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.action_check_in_photo)).performClick()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_back)).performClick()

        assertTrue(edited)
        assertTrue(checkedIn)
        assertTrue(back)
    }

    @Test
    fun calendarArrowsFollowTheMonthLimits() {
        var previous = 0
        show(state, onPreviousMonth = { previous++ })

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_next_month))
            .performScrollTo()
            .assertIsNotEnabled()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_previous_month))
            .assertIsEnabled()
            .performClick()

        assertEquals(1, previous)
    }

    private fun show(
        state: HabitDetailUiState,
        onBack: () -> Unit = {},
        onEdit: () -> Unit = {},
        onCheckIn: () -> Unit = {},
        onDelete: () -> Unit = {},
        onPreviousMonth: () -> Unit = {},
        onNextMonth: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            LumenTheme {
                HabitDetailContent(
                    state = state,
                    onBack = onBack,
                    onEdit = onEdit,
                    onCheckIn = onCheckIn,
                    onDelete = onDelete,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
            }
        }
    }
}

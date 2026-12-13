package com.ihor.lumen.ui.today

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.ihor.lumen.R
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.HabitStats
import com.ihor.lumen.data.model.HabitWithStats
import com.ihor.lumen.ui.components.MascotMood
import com.ihor.lumen.ui.theme.LumenTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class TodayContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val today = LocalDate.of(2026, 3, 11)
    private val water = item(id = 1, name = "Drink water", target = 8, amount = 6, streak = 12)
    private val reading = item(id = 2, name = "Read 10 pages", target = 10, amount = 10, streak = 13)
    private val state = TodayUiState(
        isLoading = false,
        date = today,
        partOfDay = PartOfDay.MORNING,
        hasHabits = true,
        habits = listOf(water, reading),
        doneCount = 1,
        streakDays = 13,
        mood = MascotMood.HAPPY,
        message = LumiMessage.ToGo(1)
    )

    @Test
    fun showsGreetingProgressAndHabits() {
        show(state)

        composeTestRule.onNodeWithText(context.getString(R.string.greeting_morning)).assertIsDisplayed()
        composeTestRule.onNodeWithText("1/2").assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.today_done_count, 1, 2)).assertIsDisplayed()
        composeTestRule.onNodeWithText("Drink water").assertIsDisplayed()
        composeTestRule.onNodeWithText("6 of 8 glasses").assertIsDisplayed()
        composeTestRule.onNodeWithText("Read 10 pages").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(
            context.getString(
                R.string.cd_streak_pill,
                context.resources.getQuantityString(R.plurals.streak_days, 13, 13)
            )
        ).assertIsDisplayed()
    }

    @Test
    fun checkButtonsShowWhatIsDone() {
        show(state)

        markDoneButton("Drink water").assertIsOff()
        markDoneButton("Read 10 pages").assertIsOn()
    }

    @Test
    fun checkButtonTogglesTheHabit() {
        var toggled: HabitWithStats? = null
        show(state, onToggleDone = { toggled = it })

        markDoneButton("Drink water").performClick()

        assertEquals(water, toggled)
    }

    @Test
    fun cardOpensTheHabit() {
        var opened: Long? = null
        show(state, onOpenHabit = { opened = it })

        composeTestRule.onNodeWithText("Read 10 pages").performClick()

        assertEquals(2L, opened)
    }

    @Test
    fun cameraButtonStartsPhotoCheckIn() {
        var photo: Long? = null
        show(state, onPhotoCheckIn = { photo = it })

        composeTestRule
            .onNodeWithContentDescription(context.getString(R.string.cd_photo_check_in, "Drink water"))
            .performClick()

        assertEquals(1L, photo)
    }

    @Test
    fun newHabitButtonAddsHabit() {
        var added = false
        show(state, onAddHabit = { added = true })

        newHabitButton().assertIsDisplayed().performClick()

        assertEquals(true, added)
    }

    @Test
    fun newHabitButtonHiddenWhenRailShowsIt() {
        show(state, showAddHabitButton = false)

        newHabitButton().assertDoesNotExist()
    }

    @Test
    fun emptyStateWhenThereAreNoHabits() {
        show(TodayUiState(isLoading = false, date = today))

        composeTestRule.onNodeWithText(context.getString(R.string.today_empty_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.today_section_habits)).assertDoesNotExist()
    }

    @Test
    fun stepsCardShowsLiveSteps() {
        show(state.copy(steps = StepsToday(steps = 6240, target = 8000)))

        val title = context.getString(R.string.steps_today)
        val detail = context.getString(R.string.steps_of_target, "8,000")
        composeTestRule.onNodeWithContentDescription("$title: 6,240, $detail").assertIsDisplayed()
    }

    @Test
    fun stepsCardHiddenWithoutStepCounter() {
        show(state)

        composeTestRule.onNodeWithText(context.getString(R.string.steps_today)).assertDoesNotExist()
    }

    @Test
    fun lowLightShowsWindDownMessage() {
        show(state.copy(mood = MascotMood.SLEEPY, message = LumiMessage.WindDown(1), lowLight = true))

        composeTestRule.onNodeWithText(
            context.resources.getQuantityString(R.plurals.lumi_wind_down, 1, 1)
        ).assertIsDisplayed()
    }

    private fun newHabitButton() = composeTestRule.onNodeWithText(
        context.getString(R.string.action_new_habit),
        useUnmergedTree = true
    )

    private fun markDoneButton(name: String) =
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_mark_done, name))

    private fun show(
        state: TodayUiState,
        showAddHabitButton: Boolean = true,
        onAddHabit: () -> Unit = {},
        onOpenHabit: (Long) -> Unit = {},
        onPhotoCheckIn: (Long) -> Unit = {},
        onToggleDone: (HabitWithStats) -> Unit = {}
    ) {
        composeTestRule.setContent {
            LumenTheme {
                TodayContent(
                    state = state,
                    showAddHabitButton = showAddHabitButton,
                    onAddHabit = onAddHabit,
                    onOpenHabit = onOpenHabit,
                    onPhotoCheckIn = onPhotoCheckIn,
                    onToggleDone = onToggleDone
                )
            }
        }
    }

    private fun item(id: Long, name: String, target: Int, amount: Int, streak: Int) = HabitWithStats(
        habit = Habit(
            id = id,
            name = name,
            icon = HabitIcon.WATER,
            category = HabitCategory.HEALTH,
            dailyTarget = target,
            unit = if (id == 1L) "glasses" else "pages",
            createdOn = today.minusDays(20)
        ),
        stats = HabitStats(
            todayAmount = amount,
            doneToday = amount >= target,
            currentStreak = streak,
            bestStreak = streak,
            completionRate = 0.8f
        )
    )
}

package com.ihor.lumen.ui.habit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.ihor.lumen.R
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.ui.theme.LumenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.format.TextStyle

class HabitFormContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val locale = context.resources.configuration.locales[0]
    private val editState = HabitFormUiState(
        isEditing = true,
        form = HabitForm(
            name = "Drink water",
            target = "8",
            unit = "glasses",
            repeatDays = DayOfWeek.entries.toSet() - DayOfWeek.SUNDAY
        )
    )

    @Test
    fun newHabitShowsItsTitle() {
        show(HabitFormUiState())

        composeTestRule.onNodeWithText(context.getString(R.string.title_new_habit)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.field_habit_name)).assertIsDisplayed()
    }

    @Test
    fun editShowsTheHabitValues() {
        show(editState)

        composeTestRule.onNodeWithText(context.getString(R.string.title_edit_habit)).assertIsDisplayed()
        composeTestRule.onNodeWithText("Drink water").assertIsDisplayed()
        composeTestRule.onNodeWithText("glasses").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.icon_water)).assertIsSelected()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.icon_walk)).assertIsNotSelected()
        dayButton(DayOfWeek.MONDAY).performScrollTo().assertIsOn()
        dayButton(DayOfWeek.SUNDAY).performScrollTo().assertIsOff()
    }

    @Test
    fun typingANameIsReported() {
        var name = ""
        show(HabitFormUiState(), onNameChange = { name = it })

        composeTestRule.onNodeWithText(context.getString(R.string.field_habit_name)).performTextInput("Read")

        assertEquals("Read", name)
    }

    @Test
    fun pickingIconCategoryAndDayIsReported() {
        var icon: HabitIcon? = null
        var category: HabitCategory? = null
        var day: DayOfWeek? = null
        show(
            editState,
            onIconSelect = { icon = it },
            onCategorySelect = { category = it },
            onDayToggle = { day = it }
        )

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.icon_walk)).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.category_fitness)).performClick()
        dayButton(DayOfWeek.SUNDAY).performScrollTo().performClick()

        assertEquals(HabitIcon.WALK, icon)
        assertEquals(HabitCategory.FITNESS, category)
        assertEquals(DayOfWeek.SUNDAY, day)
    }

    @Test
    fun reminderRowSwitchesTheReminder() {
        var reminder: Boolean? = null
        show(editState, onReminderChange = { reminder = it })

        composeTestRule.onNodeWithText(context.getString(R.string.form_remind_me))
            .performScrollTo()
            .assertIsOn()
            .performClick()

        assertEquals(false, reminder)
    }

    @Test
    fun errorsAreShownUnderTheirFields() {
        show(
            HabitFormUiState(
                showErrors = true,
                form = HabitForm(name = "", target = "0", repeatDays = emptySet())
            )
        )

        composeTestRule.onNodeWithText(context.getString(R.string.error_name_required)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.error_target_invalid)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.error_days_required))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun saveAndCloseAreReported() {
        var saved = false
        var closed = false
        show(editState, onSave = { saved = true }, onClose = { closed = true })

        composeTestRule.onNodeWithText(context.getString(R.string.action_save)).performClick()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_close)).performClick()

        assertTrue(saved)
        assertTrue(closed)
    }

    private fun dayButton(day: DayOfWeek) =
        composeTestRule.onNodeWithContentDescription(day.getDisplayName(TextStyle.FULL, locale))

    private fun show(
        state: HabitFormUiState,
        onNameChange: (String) -> Unit = {},
        onIconSelect: (HabitIcon) -> Unit = {},
        onCategorySelect: (HabitCategory) -> Unit = {},
        onDayToggle: (DayOfWeek) -> Unit = {},
        onReminderChange: (Boolean) -> Unit = {},
        onSave: () -> Unit = {},
        onClose: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            LumenTheme {
                HabitFormContent(
                    state = state,
                    onNameChange = onNameChange,
                    onIconSelect = onIconSelect,
                    onCategorySelect = onCategorySelect,
                    onTargetChange = {},
                    onUnitChange = {},
                    onDayToggle = onDayToggle,
                    onReminderChange = onReminderChange,
                    onSave = onSave,
                    onClose = onClose
                )
            }
        }
    }
}

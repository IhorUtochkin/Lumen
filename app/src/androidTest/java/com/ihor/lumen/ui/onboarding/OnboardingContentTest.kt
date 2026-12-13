package com.ihor.lumen.ui.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.ihor.lumen.R
import com.ihor.lumen.ui.theme.LumenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OnboardingContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val state = OnboardingUiState(stepPermissionGranted = false)

    @Test
    fun showsLumiAndTheDefaultPicks() {
        show(state)

        composeTestRule.onNodeWithText(context.getString(R.string.onboarding_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.starter_drink_water)).assertIsSelected()
        composeTestRule.onNodeWithText(context.getString(R.string.starter_walk)).assertIsSelected()
        composeTestRule.onNodeWithText(context.getString(R.string.starter_meditate))
            .performScrollTo()
            .assertIsNotSelected()
    }

    @Test
    fun tappingAChipTogglesIt() {
        var toggled: StarterHabit? = null
        show(state, onTogglePick = { toggled = it })

        composeTestRule.onNodeWithText(context.getString(R.string.starter_sleep)).performScrollTo().performClick()

        assertEquals(StarterHabit.SLEEP, toggled)
    }

    @Test
    fun allowAsksForStepPermission() {
        var asked = false
        show(state, onAllowSteps = { asked = true })

        composeTestRule.onNodeWithText(context.getString(R.string.action_allow)).performScrollTo().performClick()

        assertTrue(asked)
    }

    @Test
    fun allowedButtonIsDisabledOnceGranted() {
        show(state.copy(stepPermissionGranted = true))

        composeTestRule.onNodeWithText(context.getString(R.string.onboarding_steps_allowed))
            .performScrollTo()
            .assertIsNotEnabled()
    }

    @Test
    fun phoneWithoutStepCounterSaysSo() {
        show(state.copy(hasStepCounter = false))

        composeTestRule.onNodeWithText(context.getString(R.string.onboarding_steps_missing))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.action_allow)).assertDoesNotExist()
    }

    @Test
    fun getStartedAndSkipReportTheChoice() {
        var started = false
        var skipped = false
        show(state, onGetStarted = { started = true }, onSkip = { skipped = true })

        composeTestRule.onNodeWithText(context.getString(R.string.onboarding_get_started)).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.onboarding_skip)).performClick()

        assertTrue(started)
        assertTrue(skipped)
    }

    private fun show(
        state: OnboardingUiState,
        onTogglePick: (StarterHabit) -> Unit = {},
        onAllowSteps: () -> Unit = {},
        onGetStarted: () -> Unit = {},
        onSkip: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            LumenTheme {
                OnboardingContent(
                    state = state,
                    onTogglePick = onTogglePick,
                    onAllowSteps = onAllowSteps,
                    onGetStarted = onGetStarted,
                    onSkip = onSkip
                )
            }
        }
    }
}

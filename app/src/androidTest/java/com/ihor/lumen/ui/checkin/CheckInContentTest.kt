package com.ihor.lumen.ui.checkin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.ihor.lumen.R
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.Mood
import com.ihor.lumen.ui.theme.LumenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class CheckInContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val habit = Habit(
        id = 1,
        name = "Drink water",
        icon = HabitIcon.WATER,
        category = HabitCategory.HEALTH,
        dailyTarget = 8,
        unit = "glasses",
        createdOn = LocalDate.of(2026, 1, 20)
    )
    private val state = CheckInUiState(isLoading = false, habit = habit, todayAmount = 3)
    private val liveCamera = CameraUiState(
        access = CameraAccess.GRANTED,
        isReady = true,
        hasFlash = true,
        canSwitch = true
    )

    @Test
    fun liveCameraShowsTheHabitHintAndControls() {
        show(state, liveCamera)

        composeTestRule.onNodeWithText(context.getString(R.string.check_in_title, "Drink water"))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.check_in_hint_water)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_flash)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_take_photo)).assertIsEnabled()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_switch_camera)).assertIsEnabled()
        composeTestRule.onNodeWithText(context.getString(R.string.action_save_check_in)).assertIsEnabled()
    }

    @Test
    fun missingPermissionAsksForTheCamera() {
        var asked = false
        show(state, CameraUiState(access = CameraAccess.NEEDS_PERMISSION), onAllowCamera = { asked = true })

        composeTestRule.onNodeWithText(context.getString(R.string.camera_permission_needed)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_take_photo)).assertIsNotEnabled()
        composeTestRule.onNodeWithText(context.getString(R.string.action_allow_camera)).performClick()

        assertTrue(asked)
        composeTestRule.onNodeWithText(context.getString(R.string.action_save_check_in)).assertIsEnabled()
    }

    @Test
    fun blockedPermissionPointsToSettings() {
        show(state, CameraUiState(access = CameraAccess.BLOCKED))

        composeTestRule.onNodeWithText(context.getString(R.string.camera_permission_blocked)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.action_open_settings)).assertIsDisplayed()
    }

    @Test
    fun cameraActionsAreReported() {
        var taken = false
        var switched = false
        var picked = false
        var flash = false
        show(
            state,
            liveCamera,
            onTakePhoto = { taken = true },
            onSwitchCamera = { switched = true },
            onPickPhoto = { picked = true },
            onFlashToggle = { flash = true }
        )

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_take_photo)).performClick()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_switch_camera)).performClick()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_pick_photo)).performClick()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_flash)).performClick()

        assertTrue(taken)
        assertTrue(switched)
        assertTrue(picked)
        assertTrue(flash)
    }

    @Test
    fun photoTurnsTheShutterIntoRetake() {
        var retaken = false
        show(state.copy(photoPath = "photos/missing.jpg"), liveCamera, onRetake = { retaken = true })

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_check_in_photo_preview))
            .assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_switch_camera)).assertIsNotEnabled()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_take_photo)).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_retake_photo)).performClick()

        assertTrue(retaken)
    }

    @Test
    fun moodAndNoteAreReported() {
        var mood: Mood? = null
        var note = ""
        show(state.copy(mood = Mood.OKAY), liveCamera, onMoodSelect = { mood = it }, onNoteChange = { note = it })

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.mood_okay)).assertIsSelected()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.mood_great))
            .assertIsNotSelected()
            .performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.check_in_note)).performTextInput("Felt great")

        assertEquals(Mood.GREAT, mood)
        assertEquals("Felt great", note)
    }

    @Test
    fun saveAndCloseAreReported() {
        var saved = false
        var closed = false
        show(state, liveCamera, onSave = { saved = true }, onClose = { closed = true })

        composeTestRule.onNodeWithText(context.getString(R.string.action_save_check_in)).performClick()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_close)).performClick()

        assertTrue(saved)
        assertTrue(closed)
    }

    @Test
    fun saveWaitsForTheCapture() {
        show(state, liveCamera.copy(isCapturing = true))

        composeTestRule.onNodeWithText(context.getString(R.string.action_save_check_in)).assertIsNotEnabled()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.cd_take_photo)).assertIsNotEnabled()
    }

    private fun show(
        state: CheckInUiState,
        camera: CameraUiState,
        note: String = "",
        onClose: () -> Unit = {},
        onSave: () -> Unit = {},
        onMoodSelect: (Mood) -> Unit = {},
        onNoteChange: (String) -> Unit = {},
        onTakePhoto: () -> Unit = {},
        onRetake: () -> Unit = {},
        onPickPhoto: () -> Unit = {},
        onSwitchCamera: () -> Unit = {},
        onFlashToggle: () -> Unit = {},
        onAllowCamera: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            LumenTheme {
                CheckInContent(
                    state = state,
                    note = note,
                    camera = camera,
                    onClose = onClose,
                    onSave = onSave,
                    onMoodSelect = onMoodSelect,
                    onNoteChange = onNoteChange,
                    onTakePhoto = onTakePhoto,
                    onRetake = onRetake,
                    onPickPhoto = onPickPhoto,
                    onSwitchCamera = onSwitchCamera,
                    onFlashToggle = onFlashToggle,
                    onAllowCamera = onAllowCamera
                )
            }
        }
    }
}

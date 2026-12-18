package com.ihor.lumen.ui.checkin

import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.Mood

data class CheckInUiState(
    val isLoading: Boolean = true,
    val isGone: Boolean = false,
    val habit: Habit? = null,
    val todayAmount: Int = 0,
    val photoPath: String? = null,
    val mood: Mood? = null,
    val isSaving: Boolean = false,
    val isFinished: Boolean = false,
    val photoFailed: Boolean = false
) {
    // What's left to hit today's target. Can be 0 if it's already done
    val amountToLog: Int
        get() = habit?.let { (it.dailyTarget - todayAmount).coerceAtLeast(0) } ?: 0

    val canSave: Boolean
        get() = habit != null && !isSaving && !isFinished
}

// BLOCKED = the user denied it and Android won't show the popup again, so we send them to the app settings.
// UNAVAILABLE = there's no usable camera at all.
enum class CameraAccess { GRANTED, NEEDS_PERMISSION, BLOCKED, UNAVAILABLE }

data class CameraUiState(
    val access: CameraAccess = CameraAccess.NEEDS_PERMISSION,
    val isReady: Boolean = false,
    val hasFlash: Boolean = false,
    val flashOn: Boolean = false,
    val canSwitch: Boolean = false,
    val isCapturing: Boolean = false
)

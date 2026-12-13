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
    val amountToLog: Int
        get() = habit?.let { (it.dailyTarget - todayAmount).coerceAtLeast(0) } ?: 0

    val canSave: Boolean
        get() = habit != null && !isSaving && !isFinished
}

enum class CameraAccess { GRANTED, NEEDS_PERMISSION, BLOCKED, UNAVAILABLE }

data class CameraUiState(
    val access: CameraAccess = CameraAccess.NEEDS_PERMISSION,
    val isReady: Boolean = false,
    val hasFlash: Boolean = false,
    val flashOn: Boolean = false,
    val canSwitch: Boolean = false,
    val isCapturing: Boolean = false
)

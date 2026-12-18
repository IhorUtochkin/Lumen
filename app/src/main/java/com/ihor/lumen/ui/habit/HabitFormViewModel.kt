package com.ihor.lumen.ui.habit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.settings.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

// Used for both Add and Edit. A habitId in the route means editing, no habitId means a new habit.
class HabitFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: HabitRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    reminderTimes: Flow<LocalTime> = flowOf(UserSettings.DEFAULT_REMINDER_TIME)
) : ViewModel() {

    private val habitId: Long? = savedStateHandle.get<Long>(HABIT_ID_KEY)
    private var original: Habit? = null

    private val _uiState = MutableStateFlow(
        HabitFormUiState(isEditing = habitId != null, isLoading = habitId != null)
    )
    val uiState: StateFlow<HabitFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            reminderTimes.collect { time -> _uiState.update { it.copy(reminderTime = time) } }
        }
        if (habitId != null) {
            viewModelScope.launch {
                val habit = repository.observeHabit(habitId).first()
                original = habit
                _uiState.update { state ->
                    if (habit == null) {
                        state.copy(isLoading = false, isFinished = true)
                    } else {
                        state.copy(isLoading = false, form = HabitForm.from(habit))
                    }
                }
            }
        }
    }

    fun updateName(name: String) = updateForm { it.copy(name = name.take(HabitForm.MAX_NAME_LENGTH)) }

    fun selectIcon(icon: HabitIcon) = updateForm { it.copy(icon = icon) }

    fun selectCategory(category: HabitCategory) = updateForm { it.copy(category = category) }

    // Digits only, so the target can't be text or negative
    fun updateTarget(target: String) = updateForm { form ->
        form.copy(target = target.filter { it.isDigit() }.take(HabitForm.MAX_TARGET_DIGITS))
    }

    fun updateUnit(unit: String) = updateForm { it.copy(unit = unit.take(HabitForm.MAX_UNIT_LENGTH)) }

    fun toggleDay(day: DayOfWeek) = updateForm { form ->
        form.copy(repeatDays = if (day in form.repeatDays) form.repeatDays - day else form.repeatDays + day)
    }

    fun setReminder(enabled: Boolean) = updateForm { it.copy(reminderEnabled = enabled) }

    fun save() {
        val state = _uiState.value
        // Ignore double taps on Save
        if (state.isLoading || state.isSaving || state.isFinished) return
        // Errors only show after the first Save attempt, not while you're still typing
        if (state.form.validate().isNotEmpty()) {
            _uiState.update { it.copy(showErrors = true) }
            return
        }
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            // applyTo keeps the original id and created date, so editing a habit doesn't reset its history
            val existing = original
            if (existing == null) {
                repository.addHabit(state.form.toNewHabit(createdOn = LocalDate.now(clock)))
            } else {
                repository.updateHabit(state.form.applyTo(existing))
            }
            _uiState.update { it.copy(isSaving = false, isFinished = true) }
        }
    }

    private fun updateForm(transform: (HabitForm) -> HabitForm) {
        _uiState.update { it.copy(form = transform(it.form)) }
    }

    companion object {
        const val HABIT_ID_KEY = "habitId"
    }
}

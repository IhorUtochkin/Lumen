package com.ihor.lumen.ui.habit

import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class HabitForm(
    val name: String = "",
    val icon: HabitIcon = HabitIcon.WATER,
    val category: HabitCategory = HabitCategory.HEALTH,
    val target: String = "1",
    val unit: String = "",
    val repeatDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val reminderEnabled: Boolean = true
) {
    fun validate(): Set<FormError> = buildSet {
        if (name.isBlank()) add(FormError.NAME_REQUIRED)
        if ((target.toIntOrNull() ?: 0) < 1) add(FormError.TARGET_INVALID)
        if (repeatDays.isEmpty()) add(FormError.DAYS_REQUIRED)
    }

    fun toNewHabit(createdOn: LocalDate) = Habit(
        name = name.trim(),
        icon = icon,
        category = category,
        dailyTarget = target.toInt(),
        unit = unit.trim(),
        repeatDays = repeatDays,
        reminderEnabled = reminderEnabled,
        createdOn = createdOn
    )

    fun applyTo(habit: Habit) = habit.copy(
        name = name.trim(),
        icon = icon,
        category = category,
        dailyTarget = target.toInt(),
        unit = unit.trim(),
        repeatDays = repeatDays,
        reminderEnabled = reminderEnabled
    )

    companion object {
        const val MAX_NAME_LENGTH = 40
        const val MAX_UNIT_LENGTH = 20
        const val MAX_TARGET_DIGITS = 6

        fun from(habit: Habit) = HabitForm(
            name = habit.name,
            icon = habit.icon,
            category = habit.category,
            target = habit.dailyTarget.toString(),
            unit = habit.unit,
            repeatDays = habit.repeatDays,
            reminderEnabled = habit.reminderEnabled
        )
    }
}

enum class FormError { NAME_REQUIRED, TARGET_INVALID, DAYS_REQUIRED }

data class HabitFormUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val form: HabitForm = HabitForm(),
    val showErrors: Boolean = false,
    val reminderTime: LocalTime = LocalTime.of(20, 0),
    val isSaving: Boolean = false,
    val isFinished: Boolean = false
) {
    val errors: Set<FormError> get() = if (showErrors) form.validate() else emptySet()
}

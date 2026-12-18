package com.ihor.lumen.ui.onboarding

import androidx.annotation.StringRes
import com.ihor.lumen.R
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.HabitTracking
import java.time.LocalDate

// The habits offered on the onboarding screen. Walk is the one that uses the step counter.
enum class StarterHabit(
    @param:StringRes val nameRes: Int,
    @param:StringRes val unitRes: Int,
    val icon: HabitIcon,
    val category: HabitCategory,
    val dailyTarget: Int,
    val tracking: HabitTracking = HabitTracking.MANUAL
) {
    DRINK_WATER(R.string.starter_drink_water, R.string.unit_glasses, HabitIcon.WATER, HabitCategory.HEALTH, 8),
    WALK(
        R.string.starter_walk,
        R.string.unit_steps,
        HabitIcon.WALK,
        HabitCategory.FITNESS,
        8_000,
        HabitTracking.STEP_COUNTER
    ),
    READ(R.string.starter_read, R.string.unit_pages, HabitIcon.READING, HabitCategory.MIND, 10),
    SLEEP(R.string.starter_sleep, R.string.unit_nights, HabitIcon.SLEEP, HabitCategory.SLEEP, 1),
    STRETCH(R.string.starter_stretch, R.string.unit_minutes, HabitIcon.WORKOUT, HabitCategory.FITNESS, 5),
    MEDITATE(R.string.starter_meditate, R.string.unit_minutes, HabitIcon.MINDFULNESS, HabitCategory.MIND, 10);

    fun toHabit(text: (Int) -> String, today: LocalDate): Habit = Habit(
        name = text(nameRes),
        icon = icon,
        category = category,
        dailyTarget = dailyTarget,
        unit = text(unitRes),
        tracking = tracking,
        createdOn = today
    )

    companion object {
        // Ticked by default so a new user can just press Get started
        val DEFAULT_PICKS: Set<StarterHabit> = setOf(DRINK_WATER, WALK, READ)
    }
}

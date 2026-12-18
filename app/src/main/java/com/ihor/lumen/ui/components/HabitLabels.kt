package com.ihor.lumen.ui.components

import androidx.annotation.StringRes
import com.ihor.lumen.R
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon

// Text labels for the icons and categories, used in the form and for TalkBack
@get:StringRes
val HabitIcon.labelRes: Int
    get() = when (this) {
        HabitIcon.WATER -> R.string.icon_water
        HabitIcon.WALK -> R.string.icon_walk
        HabitIcon.SLEEP -> R.string.icon_sleep
        HabitIcon.MINDFULNESS -> R.string.icon_mindfulness
        HabitIcon.READING -> R.string.icon_reading
        HabitIcon.WORKOUT -> R.string.icon_workout
    }

@get:StringRes
val HabitCategory.labelRes: Int
    get() = when (this) {
        HabitCategory.HEALTH -> R.string.category_health
        HabitCategory.FITNESS -> R.string.category_fitness
        HabitCategory.MIND -> R.string.category_mind
        HabitCategory.SLEEP -> R.string.category_sleep
    }

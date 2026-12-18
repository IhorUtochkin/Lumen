package com.ihor.lumen.ui.components

import androidx.annotation.DrawableRes
import com.ihor.lumen.R
import com.ihor.lumen.data.model.HabitIcon

// Which vector drawable (Material Symbols Rounded) goes with each habit icon
@get:DrawableRes
val HabitIcon.drawableRes: Int
    get() = when (this) {
        HabitIcon.WATER -> R.drawable.ic_water_drop
        HabitIcon.WALK -> R.drawable.ic_directions_walk
        HabitIcon.SLEEP -> R.drawable.ic_bedtime
        HabitIcon.MINDFULNESS -> R.drawable.ic_self_improvement
        HabitIcon.READING -> R.drawable.ic_menu_book
        HabitIcon.WORKOUT -> R.drawable.ic_fitness_center
    }

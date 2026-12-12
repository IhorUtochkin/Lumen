package com.ihor.lumen.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class HabitWithCheckIns(
    @Embedded
    val habit: Habit,
    @Relation(parentColumn = "id", entityColumn = "habit_id")
    val checkIns: List<CheckIn>
)

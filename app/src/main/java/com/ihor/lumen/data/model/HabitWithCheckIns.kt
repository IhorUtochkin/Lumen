package com.ihor.lumen.data.model

import androidx.room.Embedded
import androidx.room.Relation

// Room fills this in with @Relation: the habit row plus every check-in where habit_id matches
data class HabitWithCheckIns(
    @Embedded
    val habit: Habit,
    @Relation(parentColumn = "id", entityColumn = "habit_id")
    val checkIns: List<CheckIn>
)

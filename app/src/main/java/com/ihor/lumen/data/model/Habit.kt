package com.ihor.lumen.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate

enum class HabitIcon { WATER, WALK, SLEEP, MINDFULNESS, READING, WORKOUT }

enum class HabitCategory { HEALTH, FITNESS, MIND, SLEEP }

enum class HabitTracking { MANUAL, STEP_COUNTER }

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val icon: HabitIcon,
    val category: HabitCategory,
    @ColumnInfo(name = "daily_target")
    val dailyTarget: Int,
    val unit: String,
    @ColumnInfo(name = "repeat_days")
    val repeatDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    @ColumnInfo(name = "reminder_enabled")
    val reminderEnabled: Boolean = true,
    val tracking: HabitTracking = HabitTracking.MANUAL,
    @ColumnInfo(name = "created_on")
    val createdOn: LocalDate = LocalDate.now()
) {
    fun isScheduledOn(date: LocalDate): Boolean = date.dayOfWeek in repeatDays
}

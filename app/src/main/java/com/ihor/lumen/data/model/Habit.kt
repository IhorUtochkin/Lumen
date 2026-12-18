package com.ihor.lumen.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate

enum class HabitIcon { WATER, WALK, SLEEP, MINDFULNESS, READING, WORKOUT }

// Only 4 categories for now. Study, work etc. could be added later without changing the table
enum class HabitCategory { HEALTH, FITNESS, MIND, SLEEP }

enum class HabitTracking { MANUAL, STEP_COUNTER }

// A habit the user tracks, e.g. "Drink water, 8 glasses a day".
// There's no reminder time here, the app has one global time in Settings (DataStore).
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
    // STEP_COUNTER habits get filled in by the sensor instead of being ticked by hand
    val tracking: HabitTracking = HabitTracking.MANUAL,
    // So the stats don't count days from before the habit existed
    @ColumnInfo(name = "created_on")
    val createdOn: LocalDate = LocalDate.now()
) {
    fun isScheduledOn(date: LocalDate): Boolean = date.dayOfWeek in repeatDays
}

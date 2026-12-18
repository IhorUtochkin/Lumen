package com.ihor.lumen.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

// The 5 mood faces on the check-in screen. Room stores enums by name, so reordering them won't break old rows
enum class Mood { AWFUL, BAD, OKAY, GOOD, GREAT }

// One row = one check-in (e.g. "2 glasses at 3pm, with a photo"). A habit can have several per day.
// CASCADE: deleting a habit deletes its check-ins automatically.
// The (habit_id, date) index speeds up the per-day queries (and Room warns if a foreign key has no index).
@Entity(
    tableName = "check_ins",
    foreignKeys = [
        ForeignKey(
            entity = Habit::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habit_id", "date"])]
)
data class CheckIn(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "habit_id")
    val habitId: Long,
    val date: LocalDate,
    @ColumnInfo(name = "logged_at")
    val loggedAt: Instant,
    val amount: Int,
    val mood: Mood? = null,
    val note: String? = null,
    // Just the path to the file in app storage, the photo itself isn't in the database
    @ColumnInfo(name = "photo_path")
    val photoPath: String? = null,
    // Added in version 2. True for the step counter's automatic check-in
    @ColumnInfo(name = "from_sensor", defaultValue = "0")
    val fromSensor: Boolean = false
)

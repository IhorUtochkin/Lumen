package com.ihor.lumen.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

enum class Mood { AWFUL, BAD, OKAY, GOOD, GREAT }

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
    @ColumnInfo(name = "photo_path")
    val photoPath: String? = null,
    @ColumnInfo(name = "from_sensor", defaultValue = "0")
    val fromSensor: Boolean = false
)

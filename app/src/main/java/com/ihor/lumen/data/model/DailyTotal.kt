package com.ihor.lumen.data.model

import androidx.room.ColumnInfo
import java.time.LocalDate

// Not a table, just the shape of the SUM query result in CheckInDao
data class DailyTotal(
    @ColumnInfo(name = "habit_id")
    val habitId: Long,
    val date: LocalDate,
    val total: Int,
    @ColumnInfo(name = "check_ins")
    val checkIns: Int
)

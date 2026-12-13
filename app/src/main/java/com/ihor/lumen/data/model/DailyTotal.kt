package com.ihor.lumen.data.model

import androidx.room.ColumnInfo
import java.time.LocalDate

data class DailyTotal(
    @ColumnInfo(name = "habit_id")
    val habitId: Long,
    val date: LocalDate,
    val total: Int,
    @ColumnInfo(name = "check_ins")
    val checkIns: Int
)

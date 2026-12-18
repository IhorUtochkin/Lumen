package com.ihor.lumen.data.local

import androidx.room.TypeConverter
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

// Room can only save simple types (numbers, text), so these turn our types into something it can store and back again
class Converters {

    // Dates are saved as "days since 1 Jan 1970", which also sorts correctly in SQL
    @TypeConverter
    fun localDateToEpochDay(date: LocalDate): Long = date.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)

    @TypeConverter
    fun instantToEpochMilli(instant: Instant): Long = instant.toEpochMilli()

    @TypeConverter
    fun epochMilliToInstant(epochMilli: Long): Instant = Instant.ofEpochMilli(epochMilli)

    // Repeat days stored as one number, one bit per day (Mon = 1, Tue = 2, Wed = 4 ...).
    // So every day = 127 and Mon-Fri = 31.
    @TypeConverter
    fun daysToBits(days: Set<DayOfWeek>): Int =
        days.fold(0) { bits, day -> bits or (1 shl (day.value - 1)) }

    @TypeConverter
    fun bitsToDays(bits: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { bits and (1 shl (it.value - 1)) != 0 }.toSet()
}

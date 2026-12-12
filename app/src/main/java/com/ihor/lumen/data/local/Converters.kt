package com.ihor.lumen.data.local

import androidx.room.TypeConverter
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

class Converters {

    @TypeConverter
    fun localDateToEpochDay(date: LocalDate): Long = date.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)

    @TypeConverter
    fun instantToEpochMilli(instant: Instant): Long = instant.toEpochMilli()

    @TypeConverter
    fun epochMilliToInstant(epochMilli: Long): Instant = Instant.ofEpochMilli(epochMilli)

    @TypeConverter
    fun daysToBits(days: Set<DayOfWeek>): Int =
        days.fold(0) { bits, day -> bits or (1 shl (day.value - 1)) }

    @TypeConverter
    fun bitsToDays(bits: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { bits and (1 shl (it.value - 1)) != 0 }.toSet()
}

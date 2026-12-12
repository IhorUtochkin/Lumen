package com.ihor.lumen.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun repeatDays_roundTripThroughBits() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SUNDAY)

        val bits = converters.daysToBits(days)

        assertEquals(0b1000101, bits)
        assertEquals(days, converters.bitsToDays(bits))
    }

    @Test
    fun everyDay_isSevenBits() {
        assertEquals(0b1111111, converters.daysToBits(DayOfWeek.entries.toSet()))
    }

    @Test
    fun noDays_isZero() {
        assertEquals(0, converters.daysToBits(emptySet()))
        assertTrue(converters.bitsToDays(0).isEmpty())
    }

    @Test
    fun localDate_roundTripsThroughEpochDay() {
        val date = LocalDate.of(2026, 12, 12)

        assertEquals(date, converters.epochDayToLocalDate(converters.localDateToEpochDay(date)))
    }

    @Test
    fun instant_roundTripsThroughEpochMilli() {
        val instant = Instant.ofEpochMilli(1_797_000_000_000)

        assertEquals(instant, converters.epochMilliToInstant(converters.instantToEpochMilli(instant)))
    }
}

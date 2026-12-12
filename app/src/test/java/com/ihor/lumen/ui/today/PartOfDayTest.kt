package com.ihor.lumen.ui.today

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class PartOfDayTest {

    @Test
    fun morningStartsAtFive() {
        assertEquals(PartOfDay.NIGHT, PartOfDay.of(LocalTime.of(4, 59)))
        assertEquals(PartOfDay.MORNING, PartOfDay.of(LocalTime.of(5, 0)))
    }

    @Test
    fun afternoonStartsAtNoon() {
        assertEquals(PartOfDay.MORNING, PartOfDay.of(LocalTime.of(11, 59)))
        assertEquals(PartOfDay.AFTERNOON, PartOfDay.of(LocalTime.of(12, 0)))
    }

    @Test
    fun eveningStartsAtFive() {
        assertEquals(PartOfDay.AFTERNOON, PartOfDay.of(LocalTime.of(16, 59)))
        assertEquals(PartOfDay.EVENING, PartOfDay.of(LocalTime.of(17, 0)))
    }

    @Test
    fun nightStartsAtTen() {
        assertEquals(PartOfDay.EVENING, PartOfDay.of(LocalTime.of(21, 59)))
        assertEquals(PartOfDay.NIGHT, PartOfDay.of(LocalTime.of(22, 0)))
        assertEquals(PartOfDay.NIGHT, PartOfDay.of(LocalTime.MIDNIGHT))
    }
}

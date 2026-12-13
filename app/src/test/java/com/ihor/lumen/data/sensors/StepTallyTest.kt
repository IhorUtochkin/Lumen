package com.ihor.lumen.data.sensors

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StepTallyTest {

    private val today = LocalDate.of(2026, 3, 11)

    @Test
    fun firstReadingStartsAtZero() {
        val tally = StepTally.next(previous = null, counter = 15_000, today = today)

        assertEquals(StepTally(today, 0, 15_000), tally)
    }

    @Test
    fun sameDayAddsTheSteps() {
        val previous = StepTally(today, 1_000, 15_000)

        val tally = StepTally.next(previous, counter = 15_240, today = today)

        assertEquals(StepTally(today, 1_240, 15_240), tally)
    }

    @Test
    fun stepsSinceYesterdayCountForToday() {
        val previous = StepTally(today.minusDays(1), 9_000, 20_000)

        val tally = StepTally.next(previous, counter = 20_300, today = today)

        assertEquals(StepTally(today, 300, 20_300), tally)
    }

    @Test
    fun olderDayStartsOver() {
        val previous = StepTally(today.minusDays(3), 9_000, 20_000)

        val tally = StepTally.next(previous, counter = 30_000, today = today)

        assertEquals(StepTally(today, 0, 30_000), tally)
    }

    @Test
    fun rebootKeepsCountingFromTheNewCounter() {
        val previous = StepTally(today, 4_000, 50_000)

        val tally = StepTally.next(previous, counter = 120, today = today)

        assertEquals(StepTally(today, 4_120, 120), tally)
    }
}

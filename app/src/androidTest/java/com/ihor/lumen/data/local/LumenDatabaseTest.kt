package com.ihor.lumen.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.DailyTotal
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.HabitTracking
import com.ihor.lumen.data.model.Mood
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class LumenDatabaseTest {

    private lateinit var database: LumenDatabase
    private lateinit var habitDao: HabitDao
    private lateinit var checkInDao: CheckInDao

    private val today = LocalDate.of(2026, 12, 12)

    private val water = Habit(
        name = "Drink water",
        icon = HabitIcon.WATER,
        category = HabitCategory.HEALTH,
        dailyTarget = 8,
        unit = "glasses",
        createdOn = today.minusDays(30)
    )

    private val steps = Habit(
        name = "Walk 8,000 steps",
        icon = HabitIcon.WALK,
        category = HabitCategory.FITNESS,
        dailyTarget = 8000,
        unit = "steps",
        repeatDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
        reminderEnabled = false,
        tracking = HabitTracking.STEP_COUNTER,
        createdOn = today.minusDays(10)
    )

    private fun checkIn(habitId: Long, date: LocalDate, amount: Int) = CheckIn(
        habitId = habitId,
        date = date,
        loggedAt = Instant.parse("2026-12-12T20:00:00Z"),
        amount = amount
    )

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            LumenDatabase::class.java
        ).build()
        habitDao = database.habitDao()
        checkInDao = database.checkInDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun insertedHabit_isReadBackWithAllFields() = runTest {
        val id = habitDao.insert(steps)

        val stored = habitDao.observe(id).first()

        assertEquals(steps.copy(id = id), stored)
    }

    @Test
    fun habits_areListedInInsertOrder() = runTest {
        habitDao.insertAll(listOf(water, steps))

        val names = habitDao.observeAll().first().map { it.name }

        assertEquals(listOf("Drink water", "Walk 8,000 steps"), names)
        assertEquals(2, habitDao.count())
    }

    @Test
    fun updatedHabit_replacesStoredValues() = runTest {
        val id = habitDao.insert(water)

        habitDao.update(water.copy(id = id, name = "Drink more water", dailyTarget = 10))

        val stored = habitDao.observe(id).first()
        assertEquals("Drink more water", stored?.name)
        assertEquals(10, stored?.dailyTarget)
    }

    @Test
    fun checkIn_keepsOptionalMoodNoteAndPhoto() = runTest {
        val habitId = habitDao.insert(water)
        val full = checkIn(habitId, today, 8).copy(
            mood = Mood.GREAT,
            note = "Felt great",
            photoPath = "photos/1.jpg"
        )

        val id = checkInDao.insert(full)

        val stored = habitDao.observeWithCheckIns(habitId).first()?.checkIns
        assertEquals(listOf(full.copy(id = id)), stored)
    }

    @Test
    fun dailyTotals_sumCheckInsPerHabitAndDay() = runTest {
        val waterId = habitDao.insert(water)
        val stepsId = habitDao.insert(steps)
        checkInDao.insert(checkIn(waterId, today, 3))
        checkInDao.insert(checkIn(waterId, today, 4))
        checkInDao.insert(checkIn(waterId, today.minusDays(1), 8))
        checkInDao.insert(checkIn(stepsId, today, 6240))

        val totals = checkInDao.observeDailyTotals().first()

        assertEquals(
            setOf(
                DailyTotal(waterId, today.minusDays(1), 8, checkIns = 1),
                DailyTotal(waterId, today, 7, checkIns = 2),
                DailyTotal(stepsId, today, 6240, checkIns = 1)
            ),
            totals.toSet()
        )
    }

    @Test
    fun deleteForDate_removesOnlyThatDay() = runTest {
        val habitId = habitDao.insert(water)
        checkInDao.insert(checkIn(habitId, today, 8))
        checkInDao.insert(checkIn(habitId, today.minusDays(1), 8))

        checkInDao.deleteForDate(habitId, today)

        val dates = checkInDao.observeDailyTotals().first().map { it.date }
        assertEquals(listOf(today.minusDays(1)), dates)
    }

    @Test
    fun deletedCheckIn_isRemoved() = runTest {
        val habitId = habitDao.insert(water)
        val id = checkInDao.insert(checkIn(habitId, today, 8))

        checkInDao.delete(checkIn(habitId, today, 8).copy(id = id))

        assertTrue(checkInDao.observeDailyTotals().first().isEmpty())
    }

    @Test
    fun deletedHabit_takesItsCheckInsWithIt() = runTest {
        val id = habitDao.insert(water)
        checkInDao.insert(checkIn(id, today, 8))
        checkInDao.insert(checkIn(id, today.minusDays(1), 8))

        habitDao.delete(water.copy(id = id))

        assertNull(habitDao.observeWithCheckIns(id).first())
        assertTrue(checkInDao.observeDailyTotals().first().isEmpty())
    }

    @Test
    fun deleteAll_clearsHabitsAndCheckIns() = runTest {
        val id = habitDao.insert(water)
        habitDao.insert(steps)
        checkInDao.insert(checkIn(id, today, 8))

        habitDao.deleteAll()

        assertEquals(0, habitDao.count())
        assertTrue(checkInDao.observeDailyTotals().first().isEmpty())
    }
}

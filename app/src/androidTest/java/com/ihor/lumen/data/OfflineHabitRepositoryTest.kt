package com.ihor.lumen.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ihor.lumen.data.local.LumenDatabase
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.HabitTracking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class OfflineHabitRepositoryTest {

    private lateinit var database: LumenDatabase
    private lateinit var repository: HabitRepository
    private val photoStore = RecordingPhotoStore()

    private val today = LocalDate.of(2026, 12, 12)

    private val water = Habit(
        name = "Drink water",
        icon = HabitIcon.WATER,
        category = HabitCategory.HEALTH,
        dailyTarget = 8,
        unit = "glasses",
        createdOn = today.minusDays(30)
    )

    private val walk = Habit(
        name = "Walk 8,000 steps",
        icon = HabitIcon.WALK,
        category = HabitCategory.FITNESS,
        dailyTarget = 8_000,
        unit = "steps",
        tracking = HabitTracking.STEP_COUNTER,
        createdOn = today.minusDays(30)
    )

    private fun checkIn(
        habitId: Long,
        daysAgo: Long,
        amount: Int,
        hour: Int = 20,
        photoPath: String? = null
    ) = CheckIn(
        habitId = habitId,
        date = today.minusDays(daysAgo),
        loggedAt = Instant.parse("2026-12-12T%02d:00:00Z".format(hour)).minusSeconds(daysAgo * 86_400),
        amount = amount,
        photoPath = photoPath
    )

    @Before
    fun createRepository() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            LumenDatabase::class.java
        ).build()
        repository = OfflineHabitRepository(database.habitDao(), database.checkInDao(), photoStore)
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun habitsWithStats_reportTodayProgressAndStreak() = runTest {
        val id = repository.addHabit(water)
        repository.addCheckIn(checkIn(id, 2, 8))
        repository.addCheckIn(checkIn(id, 1, 8))
        repository.addCheckIn(checkIn(id, 0, 3, hour = 9))
        repository.addCheckIn(checkIn(id, 0, 3, hour = 14))

        val stats = repository.observeHabitsWithStats(today).first().single().stats

        assertEquals(6, stats.todayAmount)
        assertFalse(stats.doneToday)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.bestStreak)
    }

    @Test
    fun habitsWithStats_updateWhenACheckInIsAdded() = runTest {
        val id = repository.addHabit(water)
        assertFalse(repository.observeHabitsWithStats(today).first().single().stats.doneToday)

        repository.addCheckIn(checkIn(id, 0, 8))

        val stats = repository.observeHabitsWithStats(today).first().single().stats
        assertTrue(stats.doneToday)
        assertEquals(1, stats.currentStreak)
    }

    @Test
    fun habitHistories_sumAmountsAndCountCheckInsPerDay() = runTest {
        val id = repository.addHabit(water)
        val other = repository.addHabit(water.copy(name = "Read 10 pages"))
        repository.addCheckIn(checkIn(id, 1, 8))
        repository.addCheckIn(checkIn(id, 0, 3, hour = 9))
        repository.addCheckIn(checkIn(id, 0, 2, hour = 14))

        val histories = repository.observeHabitHistories().first().associateBy { it.habit.id }

        assertEquals(mapOf(today to 5, today.minusDays(1) to 8), histories.getValue(id).amountsByDate)
        assertEquals(mapOf(today to 2, today.minusDays(1) to 1), histories.getValue(id).checkInsByDate)
        assertTrue(histories.getValue(other).amountsByDate.isEmpty())
        assertTrue(histories.getValue(other).checkInsByDate.isEmpty())
    }

    @Test
    fun habitDetail_listsNewestCheckInFirstAndMarksDoneDays() = runTest {
        val id = repository.addHabit(water)
        repository.addCheckIn(checkIn(id, 2, 8))
        repository.addCheckIn(checkIn(id, 1, 5))
        repository.addCheckIn(checkIn(id, 0, 8))

        val detail = repository.observeHabitDetail(id, today).first()

        assertEquals(listOf(today, today.minusDays(1), today.minusDays(2)), detail?.checkIns?.map { it.date })
        assertEquals(setOf(today, today.minusDays(2)), detail?.doneDates)
        assertEquals(1, detail?.stats?.currentStreak)
    }

    @Test
    fun clearCheckIns_undoesTodaysCheckIn() = runTest {
        val id = repository.addHabit(water)
        repository.addCheckIn(checkIn(id, 0, 8))

        repository.clearCheckIns(id, today)

        assertEquals(0, repository.observeHabitsWithStats(today).first().single().stats.todayAmount)
    }

    @Test
    fun deleteHabit_removesItFromTodayAndDetail() = runTest {
        val id = repository.addHabit(water)

        repository.deleteHabit(water.copy(id = id))

        assertTrue(repository.observeHabitsWithStats(today).first().isEmpty())
        assertNull(repository.observeHabitDetail(id, today).first())
    }

    @Test
    fun hasHabits_followsAddAndDeleteAll() = runTest {
        assertFalse(repository.hasHabits())

        repository.addHabits(listOf(water, water.copy(name = "Read 10 pages")))
        assertTrue(repository.hasHabits())

        repository.deleteAllData()
        assertFalse(repository.hasHabits())
    }

    @Test
    fun deleteHabit_deletesItsPhotosOnly() = runTest {
        val id = repository.addHabit(water)
        val other = repository.addHabit(water.copy(name = "Read 10 pages"))
        repository.addCheckIn(checkIn(id, 1, 8, photoPath = "photos/a.jpg"))
        repository.addCheckIn(checkIn(id, 0, 8))
        repository.addCheckIn(checkIn(other, 0, 1, photoPath = "photos/b.jpg"))

        repository.deleteHabit(water.copy(id = id))

        assertEquals(listOf("photos/a.jpg"), photoStore.deleted)
    }

    @Test
    fun clearCheckIns_deletesThatDaysPhotos() = runTest {
        val id = repository.addHabit(water)
        repository.addCheckIn(checkIn(id, 1, 8, photoPath = "photos/yesterday.jpg"))
        repository.addCheckIn(checkIn(id, 0, 8, photoPath = "photos/today.jpg"))

        repository.clearCheckIns(id, today)

        assertEquals(listOf("photos/today.jpg"), photoStore.deleted)
    }

    @Test
    fun deleteCheckIn_deletesItsPhoto() = runTest {
        val id = repository.addHabit(water)
        val checkInId = repository.addCheckIn(checkIn(id, 0, 8, photoPath = "photos/today.jpg"))

        repository.deleteCheckIn(checkIn(id, 0, 8, photoPath = "photos/today.jpg").copy(id = checkInId))

        assertEquals(listOf("photos/today.jpg"), photoStore.deleted)
        assertEquals(0, repository.observeHabitsWithStats(today).first().single().stats.todayAmount)
    }

    @Test
    fun deleteAllData_clearsThePhotoStore() = runTest {
        repository.addHabit(water)

        repository.deleteAllData()

        assertEquals(1, photoStore.deleteAllCalls)
    }

    @Test
    fun syncSteps_logsAndUpdatesOneSensorCheckIn() = runTest {
        val walkId = repository.addHabit(walk)
        val waterId = repository.addHabit(water)

        repository.syncSteps(today, 0, Instant.parse("2026-12-12T08:00:00Z"))
        assertEquals(0, stats(walkId).todayAmount)

        repository.syncSteps(today, 3_000, Instant.parse("2026-12-12T09:00:00Z"))
        repository.syncSteps(today, 8_400, Instant.parse("2026-12-12T18:00:00Z"))

        val walkStats = stats(walkId)
        assertEquals(8_400, walkStats.todayAmount)
        assertTrue(walkStats.doneToday)
        assertEquals(0, stats(waterId).todayAmount)
        val sensorCheckIn = database.checkInDao().sensorCheckIn(walkId, today)
        assertEquals(8_400, sensorCheckIn?.amount)
        assertEquals(Instant.parse("2026-12-12T18:00:00Z"), sensorCheckIn?.loggedAt)
    }

    @Test
    fun syncSteps_keepsManualCheckInsApart() = runTest {
        val walkId = repository.addHabit(walk)
        repository.addCheckIn(checkIn(walkId, 0, 1_000))

        repository.syncSteps(today, 2_000, Instant.parse("2026-12-12T10:00:00Z"))

        assertEquals(3_000, stats(walkId).todayAmount)
        assertFalse(database.checkInDao().sensorCheckIn(walkId, today) == null)
    }

    private suspend fun stats(habitId: Long) =
        repository.observeHabitsWithStats(today).first().single { it.habit.id == habitId }.stats

    private class RecordingPhotoStore : PhotoStore {
        val deleted = mutableListOf<String>()
        var deleteAllCalls = 0

        override fun newPhotoFile(extension: String): File = File("photos/new.$extension")

        override fun importPhoto(uri: String): String? = null

        override fun delete(paths: Collection<String>) {
            deleted += paths
        }

        override fun deleteAll() {
            deleteAllCalls++
        }
    }
}

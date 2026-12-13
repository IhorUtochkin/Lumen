package com.ihor.lumen.data

import com.ihor.lumen.data.local.CheckInDao
import com.ihor.lumen.data.local.HabitDao
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitDetail
import com.ihor.lumen.data.model.HabitHistory
import com.ihor.lumen.data.model.HabitWithStats
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

class OfflineHabitRepository(
    private val habitDao: HabitDao,
    private val checkInDao: CheckInDao,
    private val photoStore: PhotoStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : HabitRepository {

    override fun observeHabitsWithStats(today: LocalDate): Flow<List<HabitWithStats>> =
        observeHabitHistories().map { histories ->
            histories.map { history ->
                HabitWithStats(
                    habit = history.habit,
                    stats = HabitStatsCalculator.calculate(history.habit, history.amountsByDate, today)
                )
            }
        }

    override fun observeHabitHistories(): Flow<List<HabitHistory>> =
        combine(habitDao.observeAll(), checkInDao.observeDailyTotals()) { habits, totals ->
            val totalsByHabit = totals.groupBy { it.habitId }
            habits.map { habit ->
                val days = totalsByHabit[habit.id].orEmpty()
                HabitHistory(
                    habit = habit,
                    amountsByDate = days.associate { it.date to it.total },
                    checkInsByDate = days.associate { it.date to it.checkIns }
                )
            }
        }

    override fun observeHabitDetail(id: Long, today: LocalDate): Flow<HabitDetail?> =
        habitDao.observeWithCheckIns(id).map { relation ->
            relation?.let {
                val amounts = it.checkIns
                    .groupingBy { checkIn -> checkIn.date }
                    .fold(0) { sum, checkIn -> sum + checkIn.amount }
                HabitDetail(
                    habit = it.habit,
                    checkIns = it.checkIns.sortedByDescending { checkIn -> checkIn.loggedAt },
                    stats = HabitStatsCalculator.calculate(it.habit, amounts, today),
                    doneDates = HabitStatsCalculator.doneDates(it.habit, amounts)
                )
            }
        }

    override fun observeHabit(id: Long): Flow<Habit?> = habitDao.observe(id)

    override suspend fun hasHabits(): Boolean = habitDao.count() > 0

    override suspend fun addHabit(habit: Habit): Long = habitDao.insert(habit)

    override suspend fun addHabits(habits: List<Habit>) {
        habitDao.insertAll(habits)
    }

    override suspend fun updateHabit(habit: Habit) = habitDao.update(habit)

    override suspend fun deleteHabit(habit: Habit) {
        val photos = checkInDao.photoPaths(habit.id)
        habitDao.delete(habit)
        deletePhotos(photos)
    }

    override suspend fun addCheckIn(checkIn: CheckIn): Long = checkInDao.insert(checkIn)

    override suspend fun deleteCheckIn(checkIn: CheckIn) {
        checkInDao.delete(checkIn)
        deletePhotos(listOfNotNull(checkIn.photoPath))
    }

    override suspend fun clearCheckIns(habitId: Long, date: LocalDate) {
        val photos = checkInDao.photoPathsOn(habitId, date)
        checkInDao.deleteForDate(habitId, date)
        deletePhotos(photos)
    }

    override suspend fun syncSteps(date: LocalDate, steps: Int, loggedAt: Instant) {
        habitDao.stepHabits().forEach { habit ->
            val existing = checkInDao.sensorCheckIn(habit.id, date)
            when {
                existing == null && steps > 0 -> checkInDao.insert(
                    CheckIn(habitId = habit.id, date = date, loggedAt = loggedAt, amount = steps, fromSensor = true)
                )
                existing != null && existing.amount != steps ->
                    checkInDao.update(existing.copy(amount = steps, loggedAt = loggedAt))
            }
        }
    }

    override suspend fun deleteAllData() {
        habitDao.deleteAll()
        withContext(ioDispatcher) { photoStore.deleteAll() }
    }

    private suspend fun deletePhotos(paths: List<String>) {
        if (paths.isNotEmpty()) withContext(ioDispatcher) { photoStore.delete(paths) }
    }
}

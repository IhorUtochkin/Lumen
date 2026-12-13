package com.ihor.lumen.data

import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitDetail
import com.ihor.lumen.data.model.HabitHistory
import com.ihor.lumen.data.model.HabitWithStats
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

interface HabitRepository {

    fun observeHabitsWithStats(today: LocalDate): Flow<List<HabitWithStats>>

    fun observeHabitHistories(): Flow<List<HabitHistory>>

    fun observeHabitDetail(id: Long, today: LocalDate): Flow<HabitDetail?>

    fun observeHabit(id: Long): Flow<Habit?>

    suspend fun hasHabits(): Boolean

    suspend fun addHabit(habit: Habit): Long

    suspend fun addHabits(habits: List<Habit>)

    suspend fun updateHabit(habit: Habit)

    suspend fun deleteHabit(habit: Habit)

    suspend fun addCheckIn(checkIn: CheckIn): Long

    suspend fun deleteCheckIn(checkIn: CheckIn)

    suspend fun clearCheckIns(habitId: Long, date: LocalDate)

    suspend fun syncSteps(date: LocalDate, steps: Int, loggedAt: Instant)

    suspend fun deleteAllData()
}

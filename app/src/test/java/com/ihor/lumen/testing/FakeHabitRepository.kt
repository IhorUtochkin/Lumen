package com.ihor.lumen.testing

import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.data.HabitStatsCalculator
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitDetail
import com.ihor.lumen.data.model.HabitHistory
import com.ihor.lumen.data.model.HabitTracking
import com.ihor.lumen.data.model.HabitWithStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.LocalDate

class FakeHabitRepository : HabitRepository {

    private val habitsFlow = MutableStateFlow<List<Habit>>(emptyList())
    private val checkInsFlow = MutableStateFlow<List<CheckIn>>(emptyList())
    private var nextHabitId = 1L
    private var nextCheckInId = 1L

    val habits: List<Habit> get() = habitsFlow.value

    val checkIns: List<CheckIn> get() = checkInsFlow.value

    override fun observeHabitsWithStats(today: LocalDate): Flow<List<HabitWithStats>> =
        combine(habitsFlow, checkInsFlow) { habits, checkIns ->
            habits.map { habit ->
                HabitWithStats(habit, HabitStatsCalculator.calculate(habit, amounts(habit.id, checkIns), today))
            }
        }

    override fun observeHabitHistories(): Flow<List<HabitHistory>> =
        combine(habitsFlow, checkInsFlow) { habits, checkIns ->
            habits.map { habit ->
                HabitHistory(
                    habit = habit,
                    amountsByDate = amounts(habit.id, checkIns),
                    checkInsByDate = checkIns.filter { it.habitId == habit.id }.groupingBy { it.date }.eachCount()
                )
            }
        }

    override fun observeHabitDetail(id: Long, today: LocalDate): Flow<HabitDetail?> =
        combine(habitsFlow, checkInsFlow) { habits, checkIns ->
            habits.find { it.id == id }?.let { habit ->
                val amounts = amounts(id, checkIns)
                HabitDetail(
                    habit = habit,
                    checkIns = checkIns.filter { it.habitId == id }.sortedByDescending { it.loggedAt },
                    stats = HabitStatsCalculator.calculate(habit, amounts, today),
                    doneDates = HabitStatsCalculator.doneDates(habit, amounts)
                )
            }
        }

    override fun observeHabit(id: Long): Flow<Habit?> =
        habitsFlow.map { habits -> habits.find { it.id == id } }

    override suspend fun hasHabits(): Boolean = habitsFlow.value.isNotEmpty()

    override suspend fun addHabit(habit: Habit): Long {
        val id = nextHabitId++
        habitsFlow.update { it + habit.copy(id = id) }
        return id
    }

    override suspend fun addHabits(habits: List<Habit>) {
        habits.forEach { addHabit(it) }
    }

    override suspend fun updateHabit(habit: Habit) {
        habitsFlow.update { habits -> habits.map { if (it.id == habit.id) habit else it } }
    }

    override suspend fun deleteHabit(habit: Habit) {
        habitsFlow.update { habits -> habits.filterNot { it.id == habit.id } }
        checkInsFlow.update { checkIns -> checkIns.filterNot { it.habitId == habit.id } }
    }

    override suspend fun addCheckIn(checkIn: CheckIn): Long {
        val id = nextCheckInId++
        checkInsFlow.update { it + checkIn.copy(id = id) }
        return id
    }

    override suspend fun deleteCheckIn(checkIn: CheckIn) {
        checkInsFlow.update { checkIns -> checkIns.filterNot { it.id == checkIn.id } }
    }

    override suspend fun clearCheckIns(habitId: Long, date: LocalDate) {
        checkInsFlow.update { checkIns -> checkIns.filterNot { it.habitId == habitId && it.date == date } }
    }

    override suspend fun syncSteps(date: LocalDate, steps: Int, loggedAt: Instant) {
        habits.filter { it.tracking == HabitTracking.STEP_COUNTER }.forEach { habit ->
            val existing = checkInsFlow.value.firstOrNull { it.habitId == habit.id && it.date == date && it.fromSensor }
            when {
                existing == null && steps > 0 -> addCheckIn(
                    CheckIn(habitId = habit.id, date = date, loggedAt = loggedAt, amount = steps, fromSensor = true)
                )
                existing != null -> checkInsFlow.update { checkIns ->
                    checkIns.map { if (it.id == existing.id) it.copy(amount = steps, loggedAt = loggedAt) else it }
                }
            }
        }
    }

    override suspend fun deleteAllData() {
        habitsFlow.value = emptyList()
        checkInsFlow.value = emptyList()
    }

    private fun amounts(habitId: Long, checkIns: List<CheckIn>): Map<LocalDate, Int> =
        checkIns.filter { it.habitId == habitId }
            .groupBy { it.date }
            .mapValues { (_, items) -> items.sumOf { it.amount } }
}

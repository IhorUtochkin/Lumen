package com.ihor.lumen.data.reminders

import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.data.settings.ReminderCheckResult
import com.ihor.lumen.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate

interface ReminderNotifier {
    fun showReminder(habitNames: List<String>)
}

class ReminderCheck(
    private val habitRepository: HabitRepository,
    private val settingsRepository: SettingsRepository,
    private val notifier: ReminderNotifier,
    private val clock: Clock = Clock.systemDefaultZone()
) {

    suspend fun run(): ReminderCheckResult {
        val settings = settingsRepository.settings.first()
        val today = LocalDate.now(clock)
        val open = if (settings.remindersEnabled) {
            habitRepository.observeHabitsWithStats(today).first()
                .filter { it.habit.reminderEnabled && it.habit.isScheduledOn(today) && !it.stats.doneToday }
                .map { it.habit.name }
        } else {
            emptyList()
        }
        if (open.isNotEmpty()) notifier.showReminder(open)
        val result = ReminderCheckResult(checkedAt = clock.instant(), openHabits = open.size)
        settingsRepository.setLastReminderCheck(result)
        return result
    }
}

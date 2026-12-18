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

// The actual "should we remind you?" logic. It's kept out of the Worker so it can be unit tested
// with a fake clock and a fake notifier (ReminderCheckTest).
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
                // Only remind about habits that are due today, not done yet, and have the reminder on
                .filter { it.habit.reminderEnabled && it.habit.isScheduledOn(today) && !it.stats.doneToday }
                .map { it.habit.name }
        } else {
            emptyList()
        }
        if (open.isNotEmpty()) notifier.showReminder(open)
        val result = ReminderCheckResult(checkedAt = clock.instant(), openHabits = open.size)
        // Saved so Settings can show when it last ran (handy proof the background work actually happened)
        settingsRepository.setLastReminderCheck(result)
        return result
    }
}

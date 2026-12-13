package com.ihor.lumen.data.reminders

import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.settings.ReminderCheckResult
import com.ihor.lumen.testing.FakeHabitRepository
import com.ihor.lumen.testing.FakeSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class ReminderCheckTest {

    private val today = LocalDate.of(2026, 3, 11)
    private val now = today.atTime(LocalTime.of(20, 0)).toInstant(ZoneOffset.UTC)
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val habitRepository = FakeHabitRepository()
    private val settingsRepository = FakeSettingsRepository()
    private val notifier = RecordingNotifier()
    private val check = ReminderCheck(habitRepository, settingsRepository, notifier, clock)

    @Test
    fun remindsAboutOpenHabitsOnly() = runTest {
        habitRepository.addHabit(habit("Drink water"))
        val readId = habitRepository.addHabit(habit("Read 10 pages", target = 1))
        habitRepository.addHabit(habit("Quiet", reminders = false))
        habitRepository.addHabit(habit("Weekend run", days = setOf(DayOfWeek.SATURDAY)))
        habitRepository.addCheckIn(CheckIn(habitId = readId, date = today, loggedAt = now, amount = 1))

        val result = check.run()

        assertEquals(listOf(listOf("Drink water")), notifier.shown)
        assertEquals(ReminderCheckResult(now, 1), result)
        assertEquals(result, settingsRepository.settings.first().lastReminderCheck)
    }

    @Test
    fun staysQuietWhenEverythingIsDone() = runTest {
        val id = habitRepository.addHabit(habit("Drink water", target = 1))
        habitRepository.addCheckIn(CheckIn(habitId = id, date = today, loggedAt = now, amount = 1))

        val result = check.run()

        assertTrue(notifier.shown.isEmpty())
        assertEquals(0, result.openHabits)
    }

    @Test
    fun staysQuietWhenRemindersAreOff() = runTest {
        habitRepository.addHabit(habit("Drink water"))
        settingsRepository.setRemindersEnabled(false)

        val result = check.run()

        assertTrue(notifier.shown.isEmpty())
        assertEquals(0, result.openHabits)
    }

    @Test
    fun delayRunsUntilTheNextReminderTime() {
        val evening = today.atTime(18, 30)

        assertEquals(
            Duration.ofMinutes(90),
            WorkManagerReminderScheduler.delayUntil(LocalTime.of(20, 0), evening)
        )
        assertEquals(
            Duration.ofHours(23).plusMinutes(30),
            WorkManagerReminderScheduler.delayUntil(LocalTime.of(18, 0), evening)
        )
    }

    private fun habit(
        name: String,
        target: Int = 8,
        reminders: Boolean = true,
        days: Set<DayOfWeek> = DayOfWeek.entries.toSet()
    ) = Habit(
        name = name,
        icon = HabitIcon.WATER,
        category = HabitCategory.HEALTH,
        dailyTarget = target,
        unit = "times",
        repeatDays = days,
        reminderEnabled = reminders,
        createdOn = today.minusDays(7)
    )

    private class RecordingNotifier : ReminderNotifier {
        val shown = mutableListOf<List<String>>()

        override fun showReminder(habitNames: List<String>) {
            shown += habitNames
        }
    }
}

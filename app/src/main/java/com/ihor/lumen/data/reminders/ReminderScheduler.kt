package com.ihor.lumen.data.reminders

import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

interface ReminderScheduler {
    fun schedule(enabled: Boolean, time: LocalTime)

    fun runNow()
}

class WorkManagerReminderScheduler(
    private val workManager: WorkManager,
    private val clock: Clock = Clock.systemDefaultZone()
) : ReminderScheduler {

    override fun schedule(enabled: Boolean, time: LocalTime) {
        if (!enabled) {
            // Reminders switched off, so remove the job
            workManager.cancelUniqueWork(DAILY_WORK)
            return
        }
        // Runs once a day. The first run waits until the chosen reminder time, after that WorkManager
        // repeats it every 24 hours, even if the phone restarts.
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntil(time, LocalDateTime.now(clock)))
            // No point draining a low battery for a habit reminder
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .addTag(REMINDER_TAG)
            .build()
        // Unique work = there's only ever one daily job. CANCEL_AND_REENQUEUE swaps it out when the time changes
        workManager.enqueueUniquePeriodicWork(DAILY_WORK, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    // The "Run now" button in Settings: same check straight away, instead of waiting for the evening
    override fun runNow() {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .addTag(REMINDER_TAG)
            .build()
        workManager.enqueueUniqueWork(RUN_NOW_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    companion object {
        const val DAILY_WORK = "daily_reminder"
        const val RUN_NOW_WORK = "reminder_run_now"
        const val REMINDER_TAG = "reminder"

        // Time left until the next reminder. If today's time has already passed, aim for tomorrow
        fun delayUntil(time: LocalTime, now: LocalDateTime): Duration {
            val today = now.toLocalDate().atTime(time)
            val next = if (today.isAfter(now)) today else today.plusDays(1)
            return Duration.between(now, next)
        }
    }
}

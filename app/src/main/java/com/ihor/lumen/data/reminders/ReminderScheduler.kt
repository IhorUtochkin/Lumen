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
            workManager.cancelUniqueWork(DAILY_WORK)
            return
        }
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntil(time, LocalDateTime.now(clock)))
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .addTag(REMINDER_TAG)
            .build()
        workManager.enqueueUniquePeriodicWork(DAILY_WORK, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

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

        fun delayUntil(time: LocalTime, now: LocalDateTime): Duration {
            val today = now.toLocalDate().atTime(time)
            val next = if (today.isAfter(now)) today else today.plusDays(1)
            return Duration.between(now, next)
        }
    }
}

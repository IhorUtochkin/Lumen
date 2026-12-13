package com.ihor.lumen.data.reminders

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class WorkManagerReminderSchedulerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = Clock.fixed(
        LocalDate.of(2026, 3, 11).atTime(18, 0).toInstant(ZoneOffset.UTC),
        ZoneOffset.UTC
    )
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: WorkManagerReminderScheduler

    @Before
    fun setUp() {
        val config = Configuration.Builder()
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        workManager = WorkManager.getInstance(context)
        scheduler = WorkManagerReminderScheduler(workManager, clock)
    }

    @Test
    fun enablingSchedulesADailyCheckAtTheReminderTime() {
        scheduler.schedule(enabled = true, time = LocalTime.of(20, 0))

        val info = workManager.getWorkInfosForUniqueWork(WorkManagerReminderScheduler.DAILY_WORK).get().single()
        assertEquals(WorkInfo.State.ENQUEUED, info.state)
        assertEquals(TimeUnit.DAYS.toMillis(1), info.periodicityInfo?.repeatIntervalMillis)
        assertTrue(info.constraints.requiresBatteryNotLow())
        assertEquals(TimeUnit.HOURS.toMillis(2), info.initialDelayMillis)
    }

    @Test
    fun disablingCancelsTheDailyCheck() {
        scheduler.schedule(enabled = true, time = LocalTime.of(20, 0))

        scheduler.schedule(enabled = false, time = LocalTime.of(20, 0))

        val info = workManager.getWorkInfosForUniqueWork(WorkManagerReminderScheduler.DAILY_WORK).get().single()
        assertEquals(WorkInfo.State.CANCELLED, info.state)
    }

    @Test
    fun runNowRunsTheCheckOnce() = runBlocking {
        scheduler.runNow()

        val info = withTimeout(TIMEOUT_MILLIS) {
            workManager.getWorkInfosForUniqueWorkFlow(WorkManagerReminderScheduler.RUN_NOW_WORK)
                .map { it.single() }
                .first { it.state.isFinished }
        }
        assertEquals(WorkInfo.State.SUCCEEDED, info.state)
    }

    @Test
    fun workerSucceeds() = runTest {
        val worker = TestListenableWorkerBuilder<ReminderWorker>(context).build()

        assertEquals(ListenableWorker.Result.success(), worker.doWork())
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
    }
}

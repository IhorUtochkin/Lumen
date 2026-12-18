package com.ihor.lumen.data.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ihor.lumen.LumenApplication

// What WorkManager actually runs in the background. CoroutineWorker so it can call suspend functions.
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // WorkManager creates the Worker, not us, so grab the dependencies from the Application
        val container = (applicationContext as LumenApplication).container
        container.reminderCheck.run()
        return Result.success()
    }
}

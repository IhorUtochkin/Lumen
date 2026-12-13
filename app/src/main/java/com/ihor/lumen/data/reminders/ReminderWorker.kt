package com.ihor.lumen.data.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ihor.lumen.LumenApplication

class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as LumenApplication).container
        container.reminderCheck.run()
        return Result.success()
    }
}

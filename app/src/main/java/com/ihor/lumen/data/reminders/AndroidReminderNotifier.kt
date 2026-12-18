package com.ihor.lumen.data.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ihor.lumen.MainActivity
import com.ihor.lumen.R

class AndroidReminderNotifier(private val context: Context) : ReminderNotifier {

    private val manager = NotificationManagerCompat.from(context)

    // The channel name is what the user sees for Lumen in the phone's notification settings
    fun createChannel() {
        val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(context.getString(R.string.reminder_channel_name))
            .setDescription(context.getString(R.string.reminder_channel_description))
            .build()
        manager.createNotificationChannel(channel)
    }

    override fun showReminder(habitNames: List<String>) {
        if (!canNotify()) return
        // Tapping the notification opens the app. Android 12+ makes you choose FLAG_IMMUTABLE or FLAG_MUTABLE
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val count = habitNames.size
        val text = context.getString(R.string.reminder_text, habitNames.joinToString(", "))
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_auto_awesome)
            .setContentTitle(context.resources.getQuantityString(R.plurals.reminder_title, count, count))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        // The permission could be switched off between the check and here, so don't crash if it is
        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            return
        }
    }

    // Android 13+ needs the POST_NOTIFICATIONS permission. Older versions just need notifications switched on
    private fun canNotify(): Boolean {
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permitted && manager.areNotificationsEnabled()
    }

    private companion object {
        const val CHANNEL_ID = "reminders"
        const val NOTIFICATION_ID = 1
    }
}

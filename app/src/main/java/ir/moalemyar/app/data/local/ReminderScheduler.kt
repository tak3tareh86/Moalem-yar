package ir.moalemyar.app.data.local

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import ir.moalemyar.app.MainActivity
import ir.moalemyar.app.R

object ReminderScheduler {
    private const val CHANNEL_ID = "moalem_yar_local_reminders_v2"

    fun schedule(context: Context, id: Long, title: String, description: String, dueAt: Long) {
        if (dueAt <= System.currentTimeMillis()) {
            cancel(context, id)
            return
        }
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            dueAt,
            pendingIntent(context, id, title, description)
        )
    }

    fun cancel(context: Context, id: Long) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).setAction(actionFor(id))
        val pending = PendingIntent.getBroadcast(
            context, id.toInt(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarm.cancel(pending)
            pending.cancel()
        }
    }

    private fun pendingIntent(context: Context, id: Long, title: String, description: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(actionFor(id))
            .putExtra("reminder_id", id)
            .putExtra("reminder_title", title)
            .putExtra("reminder_description", description)
        return PendingIntent.getBroadcast(
            context, id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionFor(id: Long) = "ir.moalemyar.app.LOCAL_REMINDER.$id"

    internal fun showNotification(context: Context, id: Long, title: String, description: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "یادآورهای معلم‌یار", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val body = description.ifBlank { "زمان یادآور فرا رسیده است." }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            id.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(context).notify(id.toInt(), notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("reminder_id", 0L)
        val title = intent.getStringExtra("reminder_title").orEmpty().ifBlank { "یادآور معلم‌یار" }
        val description = intent.getStringExtra("reminder_description").orEmpty()
        ReminderScheduler.showNotification(context, id, title, description)
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val reminders = LocalTeacherRepository(context).getReminders(includeCompleted = false)
        reminders.forEach { reminder ->
            ReminderScheduler.schedule(
                context, reminder.id, reminder.title, reminder.description, reminder.dueAt
            )
        }
    }
}

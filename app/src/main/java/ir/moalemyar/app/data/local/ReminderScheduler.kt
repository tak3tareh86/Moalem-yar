package ir.moalemyar.app.data.local

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ir.moalemyar.app.MainActivity
import ir.moalemyar.app.R

object ReminderScheduler {
    const val CHANNEL_ID = "moalem_yar_local_reminders_v3"
    private const val CONFIG_ID_OFFSET = 1_000_000
    private const val TEST_NOTIF_ID = 999_001

    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun isChannelEnabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        ensureNotificationChannel(context)
        val channel = manager.getNotificationChannel(CHANNEL_ID) ?: return true
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun areNotificationsFullyEnabled(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        return isChannelEnabled(context)
    }

    fun canScheduleExactAlarmsIfApplicable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return runCatching { alarm.canScheduleExactAlarms() }.getOrDefault(false)
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(
            CHANNEL_ID,
            "یادآورهای معلم‌یار",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "اعلان‌های زمان‌بندی‌شده یادآورها و رویدادهای تقویم"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 250L, 120L, 250L)
            enableLights(true)
            setShowBadge(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
            setSound(soundUri, audioAttrs)
        }
        manager.createNotificationChannel(channel)
    }

    fun sendTestNotification(context: Context): Boolean {
        ensureNotificationChannel(context)
        if (!areNotificationsFullyEnabled(context)) return false
        showNotification(
            context = context,
            id = TEST_NOTIF_ID.toLong(),
            title = "اعلان تستی معلم‌یار",
            description = "تنظیمات اعلان و زنگ یادآورها به‌درستی فعال است.",
            configId = -1L
        )
        return true
    }

    fun schedule(context: Context, id: Long, title: String, description: String, dueAt: Long): Boolean {
        ensureNotificationChannel(context)
        if (dueAt <= System.currentTimeMillis()) {
            cancel(context, id)
            return false
        }
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(
            context = context,
            requestCode = id.toInt(),
            action = actionFor(id),
            notifId = id.toInt(),
            title = title,
            description = description,
            configId = -1L
        )
        scheduleSafely(alarm, dueAt, pi)
        return true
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

    fun computeTriggerMillis(
        config: CalendarReminderConfigRecord,
        targetDateShamsi: String,
        targetStartTime: String
    ): Long? {
        config.customTriggerAt?.let { if (it > 0L) return it }
        val baseMillis = PersianCalendarRecurrence.toEpochMillis(
            targetDateShamsi,
            targetStartTime.ifBlank { "08:00" }
        ) ?: return null
        return baseMillis - config.offsetMinutes.toLong() * 60_000L
    }

    fun scheduleCalendarConfig(
        context: Context,
        config: CalendarReminderConfigRecord,
        targetTitle: String,
        targetDateShamsi: String,
        targetStartTime: String
    ) {
        ensureNotificationChannel(context)
        if (!config.active || config.id <= 0L) {
            cancelCalendarConfig(context, config.id)
            return
        }
        val triggerAt = computeTriggerMillis(config, targetDateShamsi, targetStartTime) ?: return
        if (triggerAt <= System.currentTimeMillis()) {
            cancelCalendarConfig(context, config.id)
            return
        }
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val reqCode = CONFIG_ID_OFFSET + (config.id % 500_000L).toInt()
        val desc = buildString {
            if (config.label.isNotBlank()) append(config.label) else append("یادآوری رویداد تقویم")
            if (targetDateShamsi.isNotBlank()) append(" • $targetDateShamsi")
            if (targetStartTime.isNotBlank()) append(" ساعت $targetStartTime")
        }
        val pi = pendingIntent(
            context = context,
            requestCode = reqCode,
            action = configActionFor(config.id),
            notifId = reqCode,
            title = targetTitle,
            description = desc,
            configId = config.id
        )
        scheduleSafely(alarm, triggerAt, pi)
    }

    fun cancelCalendarConfig(context: Context, configId: Long) {
        if (configId <= 0L) return
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val reqCode = CONFIG_ID_OFFSET + (configId % 500_000L).toInt()
        val intent = Intent(context, ReminderReceiver::class.java).setAction(configActionFor(configId))
        val pending = PendingIntent.getBroadcast(
            context, reqCode, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarm.cancel(pending)
            pending.cancel()
        }
    }

    fun cancelAllActive(context: Context) {
        runCatching {
            LocalTeacherRepository(context).getReminders(includeCompleted = true).forEach { rem ->
                cancel(context, rem.id)
            }
        }
        runCatching {
            CalendarPlanningRepository(context).getAllActiveReminderConfigs().forEach { cfg ->
                cancelCalendarConfig(context, cfg.id)
            }
        }
    }

    fun rescheduleAll(context: Context) {
        ensureNotificationChannel(context)
        val teacherRepo = LocalTeacherRepository(context)
        val calRepo = CalendarRepository(context)
        val planningRepo = CalendarPlanningRepository(context)

        runCatching {
            teacherRepo.getReminders(includeCompleted = false).forEach { reminder ->
                runCatching {
                    schedule(context, reminder.id, reminder.title, reminder.description, reminder.dueAt)
                }
            }
        }

        runCatching {
            val eventsById = calRepo.getAllEvents().associateBy { it.id }
            planningRepo.getAllActiveReminderConfigs().forEach { cfg ->
                if (cfg.sourceType == "event") {
                    val ev = eventsById[cfg.sourceId]
                    if (ev != null && !ev.completed) {
                        runCatching {
                            scheduleCalendarConfig(
                                context = context,
                                config = cfg,
                                targetTitle = ev.title,
                                targetDateShamsi = ev.startDateShamsi,
                                targetStartTime = if (ev.allDay) "08:00" else ev.startTime.ifBlank { "08:00" }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun scheduleSafely(alarm: AlarmManager, triggerAt: Long, pi: PendingIntent) {
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            runCatching { alarm.canScheduleExactAlarms() }.getOrDefault(false)
        if (canExact) {
            try {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                return
            } catch (_: SecurityException) {
                // Fall through to inexact idle-safe alarm
            }
        }
        runCatching {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }.onFailure {
            runCatching { alarm.set(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
        }
    }

    private fun pendingIntent(
        context: Context,
        requestCode: Int,
        action: String,
        notifId: Int,
        title: String,
        description: String,
        configId: Long
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(action)
            .putExtra("reminder_id", notifId.toLong())
            .putExtra("reminder_title", title)
            .putExtra("reminder_description", description)
            .putExtra("calendar_config_id", configId)
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionFor(id: Long) = "ir.moalemyar.app.LOCAL_REMINDER.$id"
    private fun configActionFor(configId: Long) = "ir.moalemyar.app.CAL_CONFIG_REMINDER.$configId"

    internal fun showNotification(
        context: Context,
        id: Long,
        title: String,
        description: String,
        configId: Long = -1L
    ) {
        ensureNotificationChannel(context)
        if (!areNotificationsFullyEnabled(context)) return

        val hidePrivate = runCatching {
            CalendarPlanningRepository(context).getPersonalizationPrefs().hideSensitiveNotificationDetails
        }.getOrDefault(true)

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

        val publicFallback = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder_notif)
            .setContentTitle("یادآور تقویم معلم‌یار")
            .setContentText("برای مشاهده جزئیات، قفل صفحه را باز کنید.")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .build()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(contentPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        if (hidePrivate) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            builder.setPublicVersion(publicFallback)
        } else {
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(id.toInt(), builder.build())
        }

        if (configId > 0L) {
            runCatching {
                MoalemYarDatabase.getInstance(context).update(
                    "calendar_event_reminders",
                    configId,
                    LocalRecordFactory.values("last_fired_at" to System.currentTimeMillis())
                )
            }
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("reminder_id", 0L)
        val configId = intent.getLongExtra("calendar_config_id", -1L)
        val title = intent.getStringExtra("reminder_title").orEmpty().ifBlank { "یادآور معلم‌یار" }
        val description = intent.getStringExtra("reminder_description").orEmpty()
        ReminderScheduler.showNotification(context, id, title, description, configId)
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
        ) {
            ReminderScheduler.rescheduleAll(context)
        }
    }
}

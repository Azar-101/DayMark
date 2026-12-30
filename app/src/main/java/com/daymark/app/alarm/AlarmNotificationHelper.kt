package com.daymark.app.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.daymark.app.MainActivity
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * Centralizes notification channels and builders for task alarms and monthly mark summaries.
 */
object AlarmNotificationHelper {

    const val ALARM_CHANNEL_ID = "daymark_alarms"
    const val MONTHLY_REPORT_CHANNEL_ID = "daymark_monthly_reports"

    private const val ALARM_NOTIFICATION_OFFSET = 100_000
    private const val MONTHLY_REPORT_NOTIFICATION_ID = 900_001

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val alarmAudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            ALARM_CHANNEL_ID,
            "Task Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Exact full-screen alarms for timed daily tasks (e.g., Gym or Run)."
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 300, 500)
            setSound(alarmSoundUri, alarmAudioAttributes)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val monthlyChannel = NotificationChannel(
            MONTHLY_REPORT_CHANNEL_ID,
            "Monthly Mark Report",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Summary of your previous month's DayMark grade on the 1st of each month."
        }

        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(monthlyChannel)
    }

    fun alarmNotificationId(taskId: Long): Int =
        ALARM_NOTIFICATION_OFFSET + (taskId.toInt() and 0x0FFF_FFFF)

    fun showAlarmNotification(
        context: Context,
        taskId: Long,
        taskTitle: String,
        alarmTime: String?,
        weight: Int
    ) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return

        val notificationId = alarmNotificationId(taskId)

        val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
            putExtra(AlarmScheduler.EXTRA_TASK_TITLE, taskTitle)
            putExtra(AlarmScheduler.EXTRA_ALARM_TIME, alarmTime)
            putExtra(AlarmScheduler.EXTRA_TASK_WEIGHT, weight)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneAction = buildReceiverAction(
            context = context,
            action = AlarmReceiver.ACTION_MARK_DONE,
            taskId = taskId,
            taskTitle = taskTitle,
            alarmTime = alarmTime,
            weight = weight,
            requestCodeSalt = 1
        )
        val snoozeAction = buildReceiverAction(
            context = context,
            action = AlarmReceiver.ACTION_SNOOZE,
            taskId = taskId,
            taskTitle = taskTitle,
            alarmTime = alarmTime,
            weight = weight,
            requestCodeSalt = 2
        )
        val skipAction = buildReceiverAction(
            context = context,
            action = AlarmReceiver.ACTION_SKIP_TODAY,
            taskId = taskId,
            taskTitle = taskTitle,
            alarmTime = alarmTime,
            weight = weight,
            requestCodeSalt = 3
        )

        val subtitle = buildString {
            if (!alarmTime.isNullOrBlank()) append(alarmTime)
            if (weight > 1) {
                if (isNotEmpty()) append(" • ")
                append("${weight}x Important")
            }
            if (isEmpty()) append("Scheduled DayMark task")
        }

        val notification = NotificationCompat.Builder(context, ALARM_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(taskTitle)
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setColor(0xFFF59E0B.toInt())
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, "Done", doneAction)
            .addAction(0, "Snooze 10m", snoozeAction)
            .addAction(0, "Skip Today", skipAction)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun cancelAlarmNotification(context: Context, taskId: Long) {
        NotificationManagerCompat.from(context).cancel(alarmNotificationId(taskId))
    }

    fun showMonthlyReportNotification(
        context: Context,
        month: YearMonth,
        averageScore: Int,
        grade: String,
        perfectDays: Int
    ) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return

        val monthLabel = month.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tab", "marks")
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            MONTHLY_REPORT_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = "Grade $grade ($averageScore/100) • $perfectDays perfect ${if (perfectDays == 1) "day" else "days"}."

        val notification = NotificationCompat.Builder(context, MONTHLY_REPORT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle("$monthLabel Mark is ready")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(0xFF22C55E.toInt())
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(MONTHLY_REPORT_NOTIFICATION_ID, notification)
    }

    private fun buildReceiverAction(
        context: Context,
        action: String,
        taskId: Long,
        taskTitle: String,
        alarmTime: String?,
        weight: Int,
        requestCodeSalt: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
            putExtra(AlarmScheduler.EXTRA_TASK_TITLE, taskTitle)
            putExtra(AlarmScheduler.EXTRA_ALARM_TIME, alarmTime)
            putExtra(AlarmScheduler.EXTRA_TASK_WEIGHT, weight)
        }
        val requestCode = ((taskId.toInt() and 0x03FF_FFFF) shl 3) or requestCodeSalt
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }
}

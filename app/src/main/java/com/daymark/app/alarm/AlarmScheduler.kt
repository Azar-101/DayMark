package com.daymark.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.daymark.app.MainActivity
import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.local.entity.TaskStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Schedules and cancels exact alarms for individual timed tasks (e.g., Gym or Run).
 *
 * Uses [AlarmManager.setAlarmClock] when exact-alarm permission is granted so alarms fire
 * reliably even in deep Doze mode and show the system alarm icon. Gracefully falls back
 * to [AlarmManager.setAndAllowWhileIdle] if the user has revoked exact-alarm permission.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /**
     * Result returned to callers/UI so they can surface a permission prompt if needed.
     */
    sealed interface ScheduleResult {
        data class ScheduledExact(val triggerAtMillis: Long) : ScheduleResult
        data class ScheduledInexactFallback(val triggerAtMillis: Long) : ScheduleResult
        data object Skipped : ScheduleResult
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * Schedules an alarm for [task] on its [DailyTaskEntity.dateIso] date at [DailyTaskEntity.alarmTime].
     * No-ops cleanly if the task is already completed/excused, has no alarm enabled, or is in the past.
     */
    fun scheduleTaskAlarm(task: DailyTaskEntity): ScheduleResult {
        if (!task.hasAlarm || task.alarmTime.isNullOrBlank() || task.status != TaskStatus.PENDING) {
            cancelTaskAlarm(task.id)
            return ScheduleResult.Skipped
        }

        val triggerAtMillis = computeTriggerMillis(task.dateIso, task.alarmTime)
            ?: return ScheduleResult.Skipped

        if (triggerAtMillis <= System.currentTimeMillis()) {
            return ScheduleResult.Skipped
        }

        return scheduleAt(
            taskId = task.id,
            taskTitle = task.title,
            alarmTime = task.alarmTime,
            weight = task.weight,
            triggerAtMillis = triggerAtMillis
        )
    }

    /**
     * Re-schedules [taskId] to fire again after [snoozeMinutes] minutes (default 10).
     * Reuses the same [PendingIntent] request code so completing or skipping the task
     * automatically cancels any pending snooze.
     */
    fun scheduleSnooze(
        taskId: Long,
        taskTitle: String,
        weight: Int,
        snoozeMinutes: Long = DEFAULT_SNOOZE_MINUTES
    ): ScheduleResult {
        val triggerAtMillis = System.currentTimeMillis() + (snoozeMinutes * 60_000L)
        val formattedTime = Instant.ofEpochMilli(triggerAtMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
            .format(TIME_FORMAT_24H)

        return scheduleAt(
            taskId = taskId,
            taskTitle = taskTitle,
            alarmTime = formattedTime,
            weight = weight,
            triggerAtMillis = triggerAtMillis
        )
    }

    /**
     * Cancels any scheduled alarm (or snooze) and clears its active notification.
     */
    fun cancelTaskAlarm(taskId: Long) {
        val pendingIntent = buildTriggerPendingIntent(
            taskId = taskId,
            taskTitle = "",
            alarmTime = null,
            weight = 1,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        AlarmNotificationHelper.cancelAlarmNotification(context, taskId)
    }

    private fun scheduleAt(
        taskId: Long,
        taskTitle: String,
        alarmTime: String?,
        weight: Int,
        triggerAtMillis: Long
    ): ScheduleResult {
        val triggerIntent = buildTriggerPendingIntent(
            taskId = taskId,
            taskTitle = taskTitle,
            alarmTime = alarmTime,
            weight = weight,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return ScheduleResult.Skipped

        val showIntent = PendingIntent.getActivity(
            context,
            taskId.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return try {
            if (canScheduleExactAlarms()) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(alarmClockInfo, triggerIntent)
                ScheduleResult.ScheduledExact(triggerAtMillis)
            } else {
                // Avoid SecurityException on Android 12+ if exact alarm permission is denied
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    triggerIntent
                )
                ScheduleResult.ScheduledInexactFallback(triggerAtMillis)
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm permission revoked; falling back to inexact alarm.", se)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                triggerIntent
            )
            ScheduleResult.ScheduledInexactFallback(triggerAtMillis)
        }
    }

    private fun buildTriggerPendingIntent(
        taskId: Long,
        taskTitle: String,
        alarmTime: String?,
        weight: Int,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TITLE, taskTitle)
            putExtra(EXTRA_ALARM_TIME, alarmTime)
            putExtra(EXTRA_TASK_WEIGHT, weight)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeForTask(taskId),
            intent,
            flags
        )
    }

    private fun requestCodeForTask(taskId: Long): Int = taskId.toInt() and 0x0FFF_FFFF

    private fun computeTriggerMillis(dateIso: String, alarmTime24h: String): Long? {
        return try {
            val date = LocalDate.parse(dateIso)
            val time = LocalTime.parse(alarmTime24h.trim(), TIME_FORMAT_24H)
            date.atTime(time)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        } catch (e: DateTimeParseException) {
            Log.e(TAG, "Invalid alarm date/time: $dateIso $alarmTime24h", e)
            null
        }
    }

    companion object {
        private const val TAG = "AlarmScheduler"
        const val DEFAULT_SNOOZE_MINUTES = 10L
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TITLE = "extra_task_title"
        const val EXTRA_ALARM_TIME = "extra_alarm_time"
        const val EXTRA_TASK_WEIGHT = "extra_task_weight"
        val TIME_FORMAT_24H: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}

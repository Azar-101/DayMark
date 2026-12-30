package com.daymark.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.daymark.app.DayMarkApplication
import com.daymark.app.data.local.entity.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles exact alarm triggers and notification action buttons (`Done`, `Snooze`, `Skip Today`).
 *
 * Uses [goAsync] to safely perform Room I/O off the main thread before Android reclaims the process.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val app = context.applicationContext as? DayMarkApplication ?: return
        val container = app.container
        val pendingResult = goAsync()

        val fallbackTitle = intent.getStringExtra(AlarmScheduler.EXTRA_TASK_TITLE) ?: "Scheduled Task"
        val fallbackTime = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_TIME)
        val fallbackWeight = intent.getIntExtra(AlarmScheduler.EXTRA_TASK_WEIGHT, 1)

        receiverScope.launch {
            try {
                when (intent.action) {
                    ACTION_TRIGGER_ALARM -> {
                        // Guard against stale alarms if the task was already completed or excused.
                        val task = container.repository.getTaskById(taskId)
                        if (task == null || task.status != TaskStatus.PENDING) {
                            AlarmNotificationHelper.cancelAlarmNotification(context, taskId)
                            return@launch
                        }
                        AlarmNotificationHelper.showAlarmNotification(
                            context = context,
                            taskId = task.id,
                            taskTitle = task.title,
                            alarmTime = task.alarmTime ?: fallbackTime,
                            weight = task.weight
                        )
                    }

                    ACTION_MARK_DONE -> {
                        container.repository.updateTaskStatus(taskId, TaskStatus.DONE)
                        AlarmNotificationHelper.cancelAlarmNotification(context, taskId)
                    }

                    ACTION_SKIP_TODAY -> {
                        container.repository.updateTaskStatus(taskId, TaskStatus.SKIPPED_EXCUSED)
                        AlarmNotificationHelper.cancelAlarmNotification(context, taskId)
                    }

                    ACTION_SNOOZE -> {
                        val task = container.repository.getTaskById(taskId)
                        AlarmNotificationHelper.cancelAlarmNotification(context, taskId)
                        if (task != null && task.status == TaskStatus.PENDING) {
                            container.alarmScheduler.scheduleSnooze(
                                taskId = task.id,
                                taskTitle = task.title,
                                weight = task.weight,
                                snoozeMinutes = AlarmScheduler.DEFAULT_SNOOZE_MINUTES
                            )
                        } else if (task == null) {
                            container.alarmScheduler.scheduleSnooze(
                                taskId = taskId,
                                taskTitle = fallbackTitle,
                                weight = fallbackWeight,
                                snoozeMinutes = AlarmScheduler.DEFAULT_SNOOZE_MINUTES
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.daymark.app.action.TRIGGER_ALARM"
        const val ACTION_MARK_DONE = "com.daymark.app.action.MARK_DONE"
        const val ACTION_SNOOZE = "com.daymark.app.action.SNOOZE"
        const val ACTION_SKIP_TODAY = "com.daymark.app.action.SKIP_TODAY"

        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

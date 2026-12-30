package com.daymark.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.daymark.app.DayMarkApplication
import com.daymark.app.worker.DailySeedWorker
import com.daymark.app.worker.MonthlyReportWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores remaining alarms for today and re-registers WorkManager jobs after:
 * - Device reboot (`BOOT_COMPLETED`)
 * - App update (`MY_PACKAGE_REPLACED`)
 * - Manual clock or timezone change (`TIME_SET`, `TIMEZONE_CHANGED`)
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val app = context.applicationContext as? DayMarkApplication ?: return
        val pendingResult = goAsync()

        scope.launch {
            try {
                // Ensure today's checklist exists (e.g., if reboot happened after midnight)
                app.container.repository.ensureTodayTasksExist()
                // Reschedule only PENDING tasks whose alarm time is still in the future
                app.container.repository.rescheduleTodayAlarms()
                // Re-enqueue periodic background jobs
                DailySeedWorker.enqueueNextMidnight(context)
                MonthlyReportWorker.enqueueNextMonthStart(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

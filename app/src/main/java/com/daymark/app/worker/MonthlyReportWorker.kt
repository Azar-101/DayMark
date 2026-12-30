package com.daymark.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.daymark.app.DayMarkApplication
import com.daymark.app.alarm.AlarmNotificationHelper
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.util.concurrent.TimeUnit

/**
 * Posts a monthly report card notification on the 1st of each month summarizing the
 * previous month's average mark, letter grade, and number of 100% days.
 */
class MonthlyReportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? DayMarkApplication ?: return Result.failure()
        return runCatching {
            val previousMonth = YearMonth.from(LocalDate.now()).minusMonths(1)
            val summary = app.container.repository.calculateMonthlySummary(previousMonth)

            if (summary.loggedDays > 0) {
                AlarmNotificationHelper.showMonthlyReportNotification(
                    context = applicationContext,
                    month = previousMonth,
                    averageScore = summary.averageScore,
                    grade = summary.grade,
                    perfectDays = summary.perfectDays
                )
            }

            enqueueNextMonthStart(applicationContext)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "daymark_monthly_report"

        /**
         * Schedules notification for 09:00 on the 1st day of next month.
         */
        fun enqueueNextMonthStart(context: Context) {
            val now = LocalDateTime.now()
            val firstOfNextMonth = now.toLocalDate()
                .withDayOfMonth(1)
                .plusMonths(1)
                .atTime(LocalTime.of(9, 0))
            val delayMillis = Duration.between(now, firstOfNextMonth).toMillis().coerceAtLeast(60_000L)

            val request = OneTimeWorkRequestBuilder<MonthlyReportWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}

package com.daymark.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.daymark.app.DayMarkApplication
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Midnight backup worker that materializes the new day's checklist from the active
 * Master Template and schedules exact alarms for timed tasks before the user wakes up.
 */
class DailySeedWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? DayMarkApplication ?: return Result.failure()
        return runCatching {
            val today = LocalDate.now()
            app.container.repository.ensureTodayTasksExist(today)
            app.container.repository.rescheduleTodayAlarms(today)
            enqueueNextMidnight(applicationContext)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "daymark_midnight_seed"

        /**
         * Chains a one-time worker shortly after local midnight (00:05) so DST transitions
         * and timezone changes never drift a fixed 24h periodic schedule.
         */
        fun enqueueNextMidnight(context: Context) {
            val now = LocalDateTime.now()
            val nextRun = now.toLocalDate()
                .plusDays(1)
                .atTime(LocalTime.of(0, 5))
            val delayMillis = Duration.between(now, nextRun).toMillis().coerceAtLeast(60_000L)

            val request = OneTimeWorkRequestBuilder<DailySeedWorker>()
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

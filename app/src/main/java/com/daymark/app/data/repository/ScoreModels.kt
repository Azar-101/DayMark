package com.daymark.app.data.repository

import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.local.entity.TaskStatus
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/**
 * Result of scoring a single day's task list.
 *
 * Formula:
 * `((DONE base weights) + (DONE bonus weights)) / (non-EXCUSED base weights) * 100`
 *
 * Excused (`SKIPPED_EXCUSED`) tasks are removed from the denominator so sick or rest days
 * do not unfairly drag down the mark. Bonus tasks only add to the numerator when completed.
 */
data class DailyScoreResult(
    val completedBaseWeight: Int,
    val bonusWeightEarned: Int,
    val denominatorWeight: Int,
    val doneCount: Int,
    val pendingCount: Int,
    val skippedCount: Int,
    val rawPercent: Double?,
    val displayPercent: Int?,
    val ringProgress: Float
) {
    val hasScorableTasks: Boolean get() = denominatorWeight > 0
    val isPerfectDay: Boolean get() = hasScorableTasks && rawPercent != null && rawPercent >= 100.0
}

/**
 * Monthly report card aggregate shown on the Marks tab and 1st-of-month notification.
 */
data class MonthlyMarkSummary(
    val month: YearMonth,
    val averageScore: Int,
    val grade: String,
    val loggedDays: Int,
    val perfectDays: Int,
    val bestStreak: Int,
    val strongestHabitTitle: String?,
    val strongestHabitCount: Int,
    val mostSkippedTitle: String?,
    val mostSkippedCount: Int,
    val dailyScoresByDate: Map<LocalDate, DailyScoreResult>
)

/**
 * Quarter pacing indicator for Yearly Resolutions.
 */
enum class PacingStatus {
    ON_TRACK,
    BEHIND,
    COMPLETED
}

object ScoreCalculator {

    fun calculateDailyScore(tasks: List<DailyTaskEntity>): DailyScoreResult {
        var completedBaseWeight = 0
        var bonusWeightEarned = 0
        var denominatorWeight = 0
        var doneCount = 0
        var pendingCount = 0
        var skippedCount = 0

        for (task in tasks) {
            when (task.status) {
                TaskStatus.DONE -> {
                    doneCount++
                    if (task.isBonus) {
                        bonusWeightEarned += task.weight
                    } else {
                        completedBaseWeight += task.weight
                        denominatorWeight += task.weight
                    }
                }

                TaskStatus.PENDING -> {
                    pendingCount++
                    if (!task.isBonus) {
                        denominatorWeight += task.weight
                    }
                }

                TaskStatus.SKIPPED_EXCUSED -> {
                    skippedCount++
                    // Deliberately excluded from denominator.
                }
            }
        }

        val rawPercent: Double? = if (denominatorWeight > 0) {
            ((completedBaseWeight + bonusWeightEarned).toDouble() / denominatorWeight.toDouble()) * 100.0
        } else {
            null
        }

        val displayPercent = rawPercent?.roundToInt()
        val ringProgress = ((rawPercent ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)

        return DailyScoreResult(
            completedBaseWeight = completedBaseWeight,
            bonusWeightEarned = bonusWeightEarned,
            denominatorWeight = denominatorWeight,
            doneCount = doneCount,
            pendingCount = pendingCount,
            skippedCount = skippedCount,
            rawPercent = rawPercent,
            displayPercent = displayPercent,
            ringProgress = ringProgress
        )
    }

    /**
     * Converts a 0..100+ average mark into the DayMark letter grade.
     */
    fun letterGrade(score: Int): String = when {
        score >= 90 -> "A+"
        score >= 80 -> "A"
        score >= 70 -> "B"
        score >= 60 -> "C"
        else -> "D"
    }

    /**
     * Computes longest consecutive streak of logged days with score >= [thresholdPercent] (default 80%).
     */
    fun computeBestStreak(
        scoresByDate: Map<LocalDate, DailyScoreResult>,
        thresholdPercent: Double = 80.0
    ): Int {
        val passingDates = scoresByDate.entries
            .filter { (it.value.rawPercent ?: -1.0) >= thresholdPercent }
            .map { it.key }
            .sorted()

        var best = 0
        var current = 0
        var prev: LocalDate? = null

        for (date in passingDates) {
            current = if (prev != null && date == prev.plusDays(1)) current + 1 else 1
            if (current > best) best = current
            prev = date
        }
        return best
    }

    /**
     * Evaluates Q1–Q4 pacing for a yearly resolution.
     */
    fun resolutionPacing(
        currentProgress: Int,
        targetCount: Int,
        resolutionYear: Int,
        today: LocalDate = LocalDate.now()
    ): PacingStatus {
        if (targetCount <= 0 || currentProgress >= targetCount) return PacingStatus.COMPLETED
        val yearFraction = when {
            resolutionYear < today.year -> 1.0
            resolutionYear > today.year -> 0.0
            else -> today.dayOfYear.toDouble() / today.lengthOfYear().toDouble()
        }
        val expectedByNow = targetCount * yearFraction
        return if (currentProgress + 0.5 >= expectedByNow) PacingStatus.ON_TRACK else PacingStatus.BEHIND
    }
}

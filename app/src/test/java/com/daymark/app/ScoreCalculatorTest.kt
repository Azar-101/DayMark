package com.daymark.app

import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.local.entity.TaskStatus
import com.daymark.app.data.repository.PacingStatus
import com.daymark.app.data.repository.ScoreCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScoreCalculatorTest {

    private fun task(
        id: Long,
        weight: Int = 1,
        status: TaskStatus = TaskStatus.PENDING,
        isBonus: Boolean = false
    ) = DailyTaskEntity(
        id = id,
        dateIso = "2026-12-30",
        title = "Task $id",
        weight = weight,
        status = status,
        isBonus = isBonus
    )

    @Test
    fun skippedExcusedTasksAreRemovedFromDenominator() {
        val result = ScoreCalculator.calculateDailyScore(
            listOf(
                task(1, weight = 2, status = TaskStatus.DONE),
                task(2, weight = 1, status = TaskStatus.PENDING),
                task(3, weight = 2, status = TaskStatus.SKIPPED_EXCUSED)
            )
        )
        // 2 done / (2 + 1) non-excused = 66.67% -> 67%
        assertEquals(2, result.completedBaseWeight)
        assertEquals(3, result.denominatorWeight)
        assertEquals(67, result.displayPercent)
        assertEquals(1, result.skippedCount)
    }

    @Test
    fun bonusTaskBoostsNumeratorWithoutIncreasingDenominator() {
        val result = ScoreCalculator.calculateDailyScore(
            listOf(
                task(1, weight = 2, status = TaskStatus.DONE),
                task(2, weight = 2, status = TaskStatus.PENDING),
                task(3, weight = 1, status = TaskStatus.DONE, isBonus = true),
                task(4, weight = 1, status = TaskStatus.PENDING, isBonus = true)
            )
        )
        // (2 + 1 bonus) / 4 = 75%
        assertEquals(3, result.completedBaseWeight + result.bonusWeightEarned)
        assertEquals(4, result.denominatorWeight)
        assertEquals(75, result.displayPercent)
    }

    @Test
    fun allSkippedDayProducesNullScoreInsteadOfNaNOrZero() {
        val result = ScoreCalculator.calculateDailyScore(
            listOf(
                task(1, weight = 2, status = TaskStatus.SKIPPED_EXCUSED),
                task(2, weight = 1, status = TaskStatus.SKIPPED_EXCUSED)
            )
        )
        assertNull(result.rawPercent)
        assertNull(result.displayPercent)
        assertEquals(0f, result.ringProgress, 0.0001f)
    }

    @Test
    fun gradeBracketsMatchSpec() {
        assertEquals("A+", ScoreCalculator.letterGrade(95))
        assertEquals("A+", ScoreCalculator.letterGrade(90))
        assertEquals("A", ScoreCalculator.letterGrade(89))
        assertEquals("A", ScoreCalculator.letterGrade(80))
        assertEquals("B", ScoreCalculator.letterGrade(74))
        assertEquals("C", ScoreCalculator.letterGrade(60))
        assertEquals("D", ScoreCalculator.letterGrade(59))
    }

    @Test
    fun resolutionPacingEvaluatesMidYearCorrectly() {
        val midYear = LocalDate.of(2026, 7, 1) // ~50% through year
        assertEquals(
            PacingStatus.ON_TRACK,
            ScoreCalculator.resolutionPacing(currentProgress = 6, targetCount = 12, resolutionYear = 2026, today = midYear)
        )
        assertEquals(
            PacingStatus.BEHIND,
            ScoreCalculator.resolutionPacing(currentProgress = 3, targetCount = 12, resolutionYear = 2026, today = midYear)
        )
        assertEquals(
            PacingStatus.COMPLETED,
            ScoreCalculator.resolutionPacing(currentProgress = 12, targetCount = 12, resolutionYear = 2026, today = midYear)
        )
    }

    @Test
    fun bestStreakCountsConsecutivePassingDays() {
        val pass = ScoreCalculator.calculateDailyScore(listOf(task(1, status = TaskStatus.DONE)))
        val fail = ScoreCalculator.calculateDailyScore(listOf(task(1, status = TaskStatus.PENDING)))
        val map = mapOf(
            LocalDate.of(2026, 12, 1) to pass,
            LocalDate.of(2026, 12, 2) to pass,
            LocalDate.of(2026, 12, 3) to fail,
            LocalDate.of(2026, 12, 4) to pass,
            LocalDate.of(2026, 12, 5) to pass,
            LocalDate.of(2026, 12, 6) to pass
        )
        assertTrue(ScoreCalculator.computeBestStreak(map) == 3)
    }
}

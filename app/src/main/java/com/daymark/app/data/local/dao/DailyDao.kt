package com.daymark.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.daymark.app.data.local.entity.DailyLogEntity
import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.local.entity.TaskStatus
import kotlinx.coroutines.flow.Flow

/**
 * Lightweight aggregate for Monthly Insights (strongest habit / most skipped task).
 */
data class TaskStatRow(
    val title: String,
    val occurrences: Int
)

@Dao
interface DailyDao {

    // --- Daily Log Header ---

    @Query("SELECT * FROM daily_logs WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getDailyLog(dateIso: String): DailyLogEntity?

    @Query("SELECT * FROM daily_logs WHERE dateIso = :dateIso LIMIT 1")
    fun observeDailyLog(dateIso: String): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    fun observeLogsInRange(startIso: String, endIso: String): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getLogsInRange(startIso: String, endIso: String): List<DailyLogEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDailyLogIfAbsent(log: DailyLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyLogEntity)

    @Query("UPDATE daily_logs SET isLocked = 1 WHERE dateIso < :todayIso AND isLocked = 0")
    suspend fun lockPastDailyLogs(todayIso: String)

    @Query("UPDATE daily_logs SET scoreSnapshot = :score WHERE dateIso = :dateIso")
    suspend fun updateScoreSnapshot(dateIso: String, score: Double?)

    // --- Daily Tasks ---

    @Query("SELECT * FROM daily_tasks WHERE dateIso = :dateIso ORDER BY sortOrder ASC, id ASC")
    fun observeTasksForDate(dateIso: String): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks WHERE dateIso = :dateIso ORDER BY sortOrder ASC, id ASC")
    suspend fun getTasksForDate(dateIso: String): List<DailyTaskEntity>

    @Query("SELECT * FROM daily_tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): DailyTaskEntity?

    @Query("SELECT * FROM daily_tasks WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC, sortOrder ASC")
    fun observeTasksInRange(startIso: String, endIso: String): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC, sortOrder ASC")
    suspend fun getTasksInRange(startIso: String, endIso: String): List<DailyTaskEntity>

    @Query(
        """
        SELECT * FROM daily_tasks
        WHERE dateIso = :dateIso
          AND status = 'PENDING'
          AND hasAlarm = 1
          AND alarmTime IS NOT NULL
        ORDER BY alarmTime ASC
        """
    )
    suspend fun getPendingAlarmTasksForDate(dateIso: String): List<DailyTaskEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM daily_tasks WHERE dateIso = :dateIso")
    suspend fun getNextSortOrder(dateIso: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDailyTasksIgnoreDuplicates(tasks: List<DailyTaskEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyTask(task: DailyTaskEntity): Long

    @Update
    suspend fun updateDailyTask(task: DailyTaskEntity)

    @Query(
        """
        UPDATE daily_tasks
        SET status = :status,
            completedAt = :completedAt
        WHERE id = :taskId
        """
    )
    suspend fun updateTaskStatus(taskId: Long, status: TaskStatus, completedAt: Long?)

    @Query("DELETE FROM daily_tasks WHERE dateIso = :dateIso AND isOneOff = 0")
    suspend fun deleteTemplateBasedTasksForDate(dateIso: String)

    @Delete
    suspend fun deleteDailyTask(task: DailyTaskEntity)

    // --- Monthly Insights ---

    @Query(
        """
        SELECT title, COUNT(*) AS occurrences
        FROM daily_tasks
        WHERE dateIso BETWEEN :startIso AND :endIso
          AND status = 'DONE'
        GROUP BY LOWER(TRIM(title))
        ORDER BY occurrences DESC
        LIMIT 1
        """
    )
    suspend fun getStrongestHabit(startIso: String, endIso: String): TaskStatRow?

    @Query(
        """
        SELECT title, COUNT(*) AS occurrences
        FROM daily_tasks
        WHERE dateIso BETWEEN :startIso AND :endIso
          AND status = 'SKIPPED_EXCUSED'
        GROUP BY LOWER(TRIM(title))
        ORDER BY occurrences DESC
        LIMIT 1
        """
    )
    suspend fun getMostSkippedTask(startIso: String, endIso: String): TaskStatRow?
}

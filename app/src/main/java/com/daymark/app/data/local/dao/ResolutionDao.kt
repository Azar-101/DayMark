package com.daymark.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.daymark.app.data.local.entity.ResolutionMilestoneEntity
import com.daymark.app.data.local.entity.YearlyResolutionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Aggregated SQL COUNT(*) result for all LINKED_HABIT resolutions in a given year.
 */
data class LinkedHabitCountRow(
    val resolutionId: Long,
    val doneCount: Int
)

@Dao
interface ResolutionDao {

    @Query("SELECT * FROM yearly_resolutions WHERE year = :year ORDER BY id ASC")
    fun observeResolutionsForYear(year: Int): Flow<List<YearlyResolutionEntity>>

    @Query("SELECT DISTINCT year FROM yearly_resolutions ORDER BY year DESC")
    fun observeAvailableYears(): Flow<List<Int>>

    @Query("SELECT * FROM yearly_resolutions WHERE id = :id LIMIT 1")
    suspend fun getResolutionById(id: Long): YearlyResolutionEntity?

    /**
     * Auto-tracks LINKED_HABIT resolutions straight from `daily_tasks` history using SQL COUNT(*).
     */
    @Query(
        """
        SELECT COUNT(*) FROM daily_tasks
        WHERE resolutionId = :resolutionId
          AND status = 'DONE'
          AND dateIso BETWEEN :yearStartIso AND :yearEndIso
        """
    )
    fun observeLinkedHabitCompletionCount(
        resolutionId: Long,
        yearStartIso: String,
        yearEndIso: String
    ): Flow<Int>

    @Query("SELECT COUNT(*) FROM daily_tasks WHERE resolutionId = :resolutionId AND status = 'DONE' AND dateIso BETWEEN :yearStartIso AND :yearEndIso")
    suspend fun getLinkedHabitCompletionCount(
        resolutionId: Long,
        yearStartIso: String,
        yearEndIso: String
    ): Int

    @Query(
        """
        SELECT resolutionId, COUNT(*) AS doneCount
        FROM daily_tasks
        WHERE resolutionId IS NOT NULL
          AND status = 'DONE'
          AND dateIso BETWEEN :yearStartIso AND :yearEndIso
        GROUP BY resolutionId
        """
    )
    fun observeLinkedHabitCountsForYear(
        yearStartIso: String,
        yearEndIso: String
    ): Flow<List<LinkedHabitCountRow>>

    @Query("SELECT * FROM yearly_resolutions WHERE type = 'LINKED_HABIT' AND isArchived = 0 ORDER BY year DESC, title ASC")
    fun observeActiveHabitResolutions(): Flow<List<YearlyResolutionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResolution(resolution: YearlyResolutionEntity): Long

    @Update
    suspend fun updateResolution(resolution: YearlyResolutionEntity)

    @Query("UPDATE yearly_resolutions SET currentCount = currentCount + :delta WHERE id = :resolutionId AND isArchived = 0")
    suspend fun incrementResolutionCount(resolutionId: Long, delta: Int)

    @Query("UPDATE yearly_resolutions SET isArchived = 1 WHERE year = :year")
    suspend fun archiveYear(year: Int)

    @Delete
    suspend fun deleteResolution(resolution: YearlyResolutionEntity)

    // --- Milestones ---

    @Query("SELECT * FROM resolution_milestones WHERE resolutionId = :resolutionId ORDER BY sortOrder ASC, id ASC")
    fun observeMilestones(resolutionId: Long): Flow<List<ResolutionMilestoneEntity>>

    @Query(
        """
        SELECT m.* FROM resolution_milestones m
        INNER JOIN yearly_resolutions r ON r.id = m.resolutionId
        WHERE r.year = :year
        ORDER BY m.sortOrder ASC, m.id ASC
        """
    )
    fun observeMilestonesForYear(year: Int): Flow<List<ResolutionMilestoneEntity>>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM resolution_milestones WHERE resolutionId = :resolutionId")
    suspend fun getNextMilestoneSortOrder(resolutionId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(milestone: ResolutionMilestoneEntity): Long

    @Update
    suspend fun updateMilestone(milestone: ResolutionMilestoneEntity)

    @Delete
    suspend fun deleteMilestone(milestone: ResolutionMilestoneEntity)
}

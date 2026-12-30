package com.daymark.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.daymark.app.data.local.entity.TemplateEntity
import com.daymark.app.data.local.entity.TemplateTaskEntity
import kotlinx.coroutines.flow.Flow

/**
 * Projection pairing a [TemplateEntity] with all of its blueprint tasks.
 */
data class TemplateWithTasks(
    @Embedded val template: TemplateEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "templateId"
    )
    val tasks: List<TemplateTaskEntity>
)

@Dao
interface TemplateDao {

    @Query("SELECT * FROM templates ORDER BY sortOrder ASC, id ASC")
    fun observeAllTemplates(): Flow<List<TemplateEntity>>

    @Query("SELECT * FROM templates ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllTemplates(): List<TemplateEntity>

    @Transaction
    @Query("SELECT * FROM templates ORDER BY sortOrder ASC, id ASC")
    fun observeTemplatesWithTasks(): Flow<List<TemplateWithTasks>>

    @Query("SELECT * FROM templates WHERE id = :templateId LIMIT 1")
    suspend fun getTemplateById(templateId: Long): TemplateEntity?

    @Query("SELECT * FROM template_tasks WHERE templateId = :templateId AND isActive = 1 ORDER BY sortOrder ASC, id ASC")
    suspend fun getActiveTasksForTemplate(templateId: Long): List<TemplateTaskEntity>

    @Query("SELECT * FROM template_tasks WHERE templateId = :templateId AND isActive = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeActiveTasksForTemplate(templateId: Long): Flow<List<TemplateTaskEntity>>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM template_tasks WHERE templateId = :templateId")
    suspend fun getNextSortOrder(templateId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: TemplateEntity): Long

    @Update
    suspend fun updateTemplate(template: TemplateEntity)

    @Delete
    suspend fun deleteTemplate(template: TemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplateTask(task: TemplateTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplateTasks(tasks: List<TemplateTaskEntity>): List<Long>

    @Update
    suspend fun updateTemplateTask(task: TemplateTaskEntity)

    @Query("UPDATE template_tasks SET isActive = 0 WHERE id = :taskId")
    suspend fun softDeleteTemplateTask(taskId: Long)

    @Delete
    suspend fun deleteTemplateTask(task: TemplateTaskEntity)

    @Query("SELECT COUNT(*) FROM templates")
    suspend fun getTemplateCount(): Int
}

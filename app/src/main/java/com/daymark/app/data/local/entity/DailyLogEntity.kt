package com.daymark.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Per-day header record keyed by ISO date ("YYYY-MM-DD").
 *
 * Presence of a row for a given date guarantees `ensureTodayTasksExist()` will not
 * re-seed or overwrite the user's "Just for Today" edits on subsequent app opens.
 *
 * @property templateNameSnapshot Preserves the template name even if renamed/deleted later.
 * @property isLocked True for past dates so history remains immutable.
 */
@Entity(
    tableName = "daily_logs",
    foreignKeys = [
        ForeignKey(
            entity = TemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["templateId"])]
)
data class DailyLogEntity(
    @PrimaryKey
    val dateIso: String,
    val templateId: Long?,
    val templateNameSnapshot: String,
    val scoreSnapshot: Double? = null,
    val isLocked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

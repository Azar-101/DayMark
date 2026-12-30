package com.daymark.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * High-level yearly goal.
 *
 * For [ResolutionType.LINKED_HABIT], progress is never stored here — it is computed live
 * from `daily_tasks` using a SQL COUNT(*) so history stays the single source of truth.
 */
@Entity(
    tableName = "yearly_resolutions",
    indices = [Index(value = ["year"])]
)
data class YearlyResolutionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val year: Int,
    val title: String,
    val description: String = "",
    val type: ResolutionType,
    val targetCount: Int = 1,
    val currentCount: Int = 0,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

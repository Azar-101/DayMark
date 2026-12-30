package com.daymark.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Reusable Master Template blueprint (e.g., Weekday, Weekend, Rest Day).
 *
 * Editing a template or its tasks never mutates historical `daily_tasks` snapshots;
 * changes only affect future days (or an explicit template swap on Today).
 *
 * @property assignedDaysOfWeek Set of ISO-8601 day numbers (1 = Monday .. 7 = Sunday).
 * @property isDefault Fallback template if no template explicitly matches a day of week.
 */
@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val assignedDaysOfWeek: Set<Int> = emptySet(),
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

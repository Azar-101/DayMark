package com.daymark.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Concrete task instance materialized for a single calendar date ("YYYY-MM-DD").
 *
 * The unique index on `(dateIso, sourceTemplateTaskId)` guarantees that concurrent
 * seeding from app startup and midnight WorkManager can never duplicate template tasks.
 * (In SQLite, multiple NULLs are allowed in a unique index, so one-off tasks are unaffected.)
 *
 * @property isOneOff True when added as "Just for Today" without updating the Master Template.
 * @property isBonus When true, completing the task adds its weight to the numerator without
 *   expanding the denominator (never penalizes the day if skipped or pending).
 * @property isOverriddenForToday True if the user edited title/weight/alarm just for today.
 */
@Entity(
    tableName = "daily_tasks",
    foreignKeys = [
        ForeignKey(
            entity = TemplateTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceTemplateTaskId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = YearlyResolutionEntity::class,
            parentColumns = ["id"],
            childColumns = ["resolutionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["dateIso"]),
        Index(value = ["resolutionId"]),
        Index(value = ["sourceTemplateTaskId"]),
        Index(value = ["dateIso", "sourceTemplateTaskId"], unique = true)
    ]
)
data class DailyTaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateIso: String,
    val sourceTemplateTaskId: Long? = null,
    val resolutionId: Long? = null,
    val title: String,
    val weight: Int = 1,
    val sortOrder: Int = 0,
    val status: TaskStatus = TaskStatus.PENDING,
    val isOneOff: Boolean = false,
    val isBonus: Boolean = false,
    val hasAlarm: Boolean = false,
    val alarmTime: String? = null,
    val completedAt: Long? = null,
    val isOverriddenForToday: Boolean = false
)

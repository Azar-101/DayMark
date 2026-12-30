package com.daymark.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A reusable task blueprint inside a [TemplateEntity].
 *
 * @property weight Importance multiplier: 1 = normal, 2 = important.
 * @property alarmTime Optional 24-hour time string ("HH:mm", e.g., "06:30") when [hasAlarm] is true.
 * @property resolutionId Optional link to a [YearlyResolutionEntity] for auto-tracking habits.
 */
@Entity(
    tableName = "template_tasks",
    foreignKeys = [
        ForeignKey(
            entity = TemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = YearlyResolutionEntity::class,
            parentColumns = ["id"],
            childColumns = ["resolutionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["templateId"]),
        Index(value = ["resolutionId"])
    ]
)
data class TemplateTaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val templateId: Long,
    val title: String,
    val weight: Int = 1,
    val sortOrder: Int = 0,
    val resolutionId: Long? = null,
    val hasAlarm: Boolean = false,
    val alarmTime: String? = null,
    val isActive: Boolean = true
)

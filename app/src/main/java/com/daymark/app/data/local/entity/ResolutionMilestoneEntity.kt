package com.daymark.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Individual checklist item belonging to a [ResolutionType.MILESTONE] resolution.
 */
@Entity(
    tableName = "resolution_milestones",
    foreignKeys = [
        ForeignKey(
            entity = YearlyResolutionEntity::class,
            parentColumns = ["id"],
            childColumns = ["resolutionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["resolutionId"])]
)
data class ResolutionMilestoneEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val resolutionId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val completedDateIso: String? = null,
    val sortOrder: Int = 0
)

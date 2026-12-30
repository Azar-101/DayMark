package com.daymark.app.data.local

import androidx.room.TypeConverter
import com.daymark.app.data.local.entity.ResolutionType
import com.daymark.app.data.local.entity.TaskStatus

/**
 * Room type converters for enums and ISO day-of-week sets.
 */
class Converters {

    @TypeConverter
    fun fromTaskStatus(status: TaskStatus): String = status.name

    @TypeConverter
    fun toTaskStatus(value: String): TaskStatus = TaskStatus.valueOf(value)

    @TypeConverter
    fun fromResolutionType(type: ResolutionType): String = type.name

    @TypeConverter
    fun toResolutionType(value: String): ResolutionType = ResolutionType.valueOf(value)

    @TypeConverter
    fun fromDayOfWeekSet(days: Set<Int>): String =
        days.sorted().joinToString(separator = ",")

    @TypeConverter
    fun toDayOfWeekSet(value: String): Set<Int> {
        if (value.isBlank()) return emptySet()
        return value.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
    }
}

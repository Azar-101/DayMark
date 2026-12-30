package com.daymark.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.daymark.app.data.local.dao.DailyDao
import com.daymark.app.data.local.dao.ResolutionDao
import com.daymark.app.data.local.dao.TemplateDao
import com.daymark.app.data.local.entity.DailyLogEntity
import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.local.entity.ResolutionMilestoneEntity
import com.daymark.app.data.local.entity.TemplateEntity
import com.daymark.app.data.local.entity.TemplateTaskEntity
import com.daymark.app.data.local.entity.YearlyResolutionEntity

/**
 * Single offline-first SQLite database for DayMark.
 *
 * Schema export is enabled in `app/build.gradle.kts` (`room.schemaLocation`) so future
 * schema versions can provide explicit, tested `Migration` objects without data loss.
 */
@Database(
    entities = [
        TemplateEntity::class,
        TemplateTaskEntity::class,
        DailyLogEntity::class,
        DailyTaskEntity::class,
        YearlyResolutionEntity::class,
        ResolutionMilestoneEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun templateDao(): TemplateDao
    abstract fun dailyDao(): DailyDao
    abstract fun resolutionDao(): ResolutionDao

    companion object {
        private const val DATABASE_NAME = "daymark.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

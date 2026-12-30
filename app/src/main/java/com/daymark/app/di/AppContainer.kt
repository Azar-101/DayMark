package com.daymark.app.di

import android.content.Context
import com.daymark.app.alarm.AlarmScheduler
import com.daymark.app.data.backup.BackupManager
import com.daymark.app.data.local.AppDatabase
import com.daymark.app.data.preferences.ThemePreferences
import com.daymark.app.data.repository.DayMarkRepository

/**
 * Lightweight manual dependency container wired once in [com.daymark.app.DayMarkApplication].
 * Cleanly replaceable with Hilt if the project scales to multi-module DI later.
 */
class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.getInstance(context)
    val alarmScheduler: AlarmScheduler = AlarmScheduler(context)
    val themePreferences: ThemePreferences = ThemePreferences(context)
    val backupManager: BackupManager = BackupManager(context, database)
    val repository: DayMarkRepository = DayMarkRepository(
        database = database,
        alarmScheduler = alarmScheduler
    )
}

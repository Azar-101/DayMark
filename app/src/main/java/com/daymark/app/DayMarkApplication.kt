package com.daymark.app

import android.app.Application
import com.daymark.app.alarm.AlarmNotificationHelper
import com.daymark.app.di.AppContainer
import com.daymark.app.worker.DailySeedWorker
import com.daymark.app.worker.MonthlyReportWorker

class DayMarkApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AlarmNotificationHelper.ensureChannels(this)
        DailySeedWorker.enqueueNextMidnight(this)
        MonthlyReportWorker.enqueueNextMonthStart(this)
    }
}

package com.easyapps.opposeconds

import android.app.Application
import com.google.android.material.color.DynamicColors

class OppoSecondsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
        TimeframeScheduler.applyScheduleNow(this)
        TimeframeScheduler.scheduleAlarms(this)
    }
}

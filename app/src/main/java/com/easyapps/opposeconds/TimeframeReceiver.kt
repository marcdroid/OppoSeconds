package com.easyapps.opposeconds

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper

class TimeframeReceiver : BroadcastReceiver() {

    private companion object {
        const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        const val BOOT_REAPPLY_DELAY_MS = 4_000L
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            ACTION_QUICKBOOT_POWERON -> {
                val appContext = context.applicationContext
                TimeframeScheduler.restoreAfterBoot(appContext, forceReapply = true)
                val pendingResult = goAsync()
                Handler(Looper.getMainLooper()).postDelayed({
                    try {
                        TimeframeScheduler.restoreAfterBoot(appContext, forceReapply = false)
                    } finally {
                        pendingResult.finish()
                    }
                }, BOOT_REAPPLY_DELAY_MS)
            }

            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                TimeframeScheduler.restoreAfterBoot(context.applicationContext, forceReapply = false)
            }

            TimeframeScheduler.ACTION_APPLY_TIMEFRAME,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                TimeframeScheduler.syncServiceAndSchedule(context)
            }
        }
    }
}

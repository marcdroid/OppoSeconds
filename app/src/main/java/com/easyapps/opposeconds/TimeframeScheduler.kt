package com.easyapps.opposeconds

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import java.util.Calendar
import java.util.Locale

object TimeframeScheduler {

    const val PREFS_NAME = "timeframe_prefs"
    const val KEY_ENABLED = "enabled"
    const val KEY_START_HOUR = "start_hour"
    const val KEY_START_MINUTE = "start_minute"
    const val KEY_END_HOUR = "end_hour"
    const val KEY_END_MINUTE = "end_minute"
    const val KEY_BOOT_HINT_DISMISSED = "boot_hint_dismissed"
    const val KEY_MANUAL_SECONDS_ENABLED = "manual_seconds_enabled"

    const val DEFAULT_START_HOUR = 8
    const val DEFAULT_START_MINUTE = 0
    const val DEFAULT_END_HOUR = 22
    const val DEFAULT_END_MINUTE = 0

    // Android SystemUI setting that controls seconds in the status bar clock
    const val KEY_CLOCK_SECONDS = "clock_seconds"

    const val ACTION_APPLY_TIMEFRAME = "com.easyapps.opposeconds.ACTION_APPLY_TIMEFRAME"

    private const val REQUEST_CODE_NEXT = 1000
    private const val REQUEST_CODE_START = 1001
    private const val REQUEST_CODE_END = 1002
    private const val TRIGGER_BUFFER_MS = 1_000L

    fun hasSecureSettingsPermission(context: Context): Boolean {
        if (context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return true
        }
        if (context.packageManager.checkPermission(
                Manifest.permission.WRITE_SECURE_SETTINGS,
                context.packageName
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            return true
        }
        // Fallback probe directly against SettingsProvider in case the in-process
        // permission cache has not invalidated yet after granting via ADB.
        return try {
            val current = Settings.Secure.getString(context.contentResolver, KEY_CLOCK_SECONDS)
            Settings.Secure.putString(context.contentResolver, KEY_CLOCK_SECONDS, current)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun isClockSecondsEnabled(context: Context): Boolean = try {
        Settings.Secure.getInt(context.contentResolver, KEY_CLOCK_SECONDS, 0) == 1
    } catch (_: Exception) {
        false
    }

    fun setClockSecondsEnabled(context: Context, enabled: Boolean): Boolean {
        val value = if (enabled) 1 else 0
        return try {
            Settings.Secure.putInt(context.contentResolver, KEY_CLOCK_SECONDS, value)
            try {
                Settings.System.putInt(context.contentResolver, KEY_CLOCK_SECONDS, value)
            } catch (_: Exception) {
            }
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun forceEnableClockSeconds(context: Context): Boolean {
        if (!hasSecureSettingsPermission(context)) return false
        // Toggle 0 -> 1 so SystemUI's ContentObserver always fires after reboot even if
        // Settings.Secure still stored 1 while SystemUI did not apply it on startup.
        setClockSecondsEnabled(context, false)
        return setClockSecondsEnabled(context, true)
    }

    fun saveManualSecondsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MANUAL_SECONDS_ENABLED, enabled)
            .apply()
    }

    fun seedManualSecondsIfUnset(context: Context) {
        if (!hasSecureSettingsPermission(context) || isScheduleEnabled(context)) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_MANUAL_SECONDS_ENABLED)) {
            prefs.edit()
                .putBoolean(KEY_MANUAL_SECONDS_ENABLED, isClockSecondsEnabled(context))
                .apply()
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun isScheduleEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return false
        val startHour = prefs.getInt(KEY_START_HOUR, DEFAULT_START_HOUR)
        val startMinute = prefs.getInt(KEY_START_MINUTE, DEFAULT_START_MINUTE)
        val endHour = prefs.getInt(KEY_END_HOUR, DEFAULT_END_HOUR)
        val endMinute = prefs.getInt(KEY_END_MINUTE, DEFAULT_END_MINUTE)
        return startHour != endHour || startMinute != endMinute
    }

    fun getFormattedScheduleRange(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return null
        val startHour = prefs.getInt(KEY_START_HOUR, DEFAULT_START_HOUR)
        val startMinute = prefs.getInt(KEY_START_MINUTE, DEFAULT_START_MINUTE)
        val endHour = prefs.getInt(KEY_END_HOUR, DEFAULT_END_HOUR)
        val endMinute = prefs.getInt(KEY_END_MINUTE, DEFAULT_END_MINUTE)
        return String.format(
            Locale.getDefault(),
            "%02d:%02d - %02d:%02d",
            startHour,
            startMinute,
            endHour,
            endMinute
        )
    }

    fun isWithinTimeframe(currentMinutes: Int, startMinutes: Int, endMinutes: Int): Boolean = when {
        startMinutes < endMinutes -> currentMinutes in startMinutes until endMinutes
        startMinutes > endMinutes -> currentMinutes >= startMinutes || currentMinutes < endMinutes
        else -> false
    }

    fun nextTriggerTimeMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis + TRIGGER_BUFFER_MS) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    fun applyScheduleNow(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return
        if (!hasSecureSettingsPermission(context)) return

        val startHour = prefs.getInt(KEY_START_HOUR, DEFAULT_START_HOUR)
        val startMinute = prefs.getInt(KEY_START_MINUTE, DEFAULT_START_MINUTE)
        val endHour = prefs.getInt(KEY_END_HOUR, DEFAULT_END_HOUR)
        val endMinute = prefs.getInt(KEY_END_MINUTE, DEFAULT_END_MINUTE)

        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val startMinutes = startHour * 60 + startMinute
        val endMinutes = endHour * 60 + endMinute
        val shouldEnable = isWithinTimeframe(currentMinutes, startMinutes, endMinutes)

        if (isClockSecondsEnabled(context) != shouldEnable) {
            setClockSecondsEnabled(context, shouldEnable)
        }
    }

    fun restoreAfterBoot(context: Context, forceReapply: Boolean = true) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (isScheduleEnabled(context)) {
            if (hasSecureSettingsPermission(context)) {
                val startHour = prefs.getInt(KEY_START_HOUR, DEFAULT_START_HOUR)
                val startMinute = prefs.getInt(KEY_START_MINUTE, DEFAULT_START_MINUTE)
                val endHour = prefs.getInt(KEY_END_HOUR, DEFAULT_END_HOUR)
                val endMinute = prefs.getInt(KEY_END_MINUTE, DEFAULT_END_MINUTE)

                val now = Calendar.getInstance()
                val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                val shouldEnable = isWithinTimeframe(
                    currentMinutes,
                    startHour * 60 + startMinute,
                    endHour * 60 + endMinute
                )
                if (shouldEnable) {
                    if (forceReapply || !isClockSecondsEnabled(context)) {
                        forceEnableClockSeconds(context)
                    }
                } else if (forceReapply || isClockSecondsEnabled(context)) {
                    setClockSecondsEnabled(context, false)
                }
            }
            syncServiceAndSchedule(context)
        } else if (prefs.getBoolean(KEY_MANUAL_SECONDS_ENABLED, false)) {
            if (forceReapply || !isClockSecondsEnabled(context)) {
                forceEnableClockSeconds(context)
            }
        }
    }

    fun syncServiceAndSchedule(context: Context) {
        applyScheduleNow(context)
        val serviceIntent = Intent(context, TimeframeService::class.java)
        if (isScheduleEnabled(context)) {
            scheduleAlarms(context)
            try {
                context.startForegroundService(serviceIntent)
            } catch (_: Exception) {
            }
        } else {
            cancelAlarms(context)
            try {
                context.stopService(serviceIntent)
            } catch (_: Exception) {
            }
        }
    }

    fun refreshServiceNotification(context: Context) {
        if (!isScheduleEnabled(context)) return
        val serviceIntent = Intent(context, TimeframeService::class.java).apply {
            action = TimeframeService.ACTION_UPDATE_NOTIFICATION
        }
        try {
            context.startForegroundService(serviceIntent)
        } catch (_: Exception) {
        }
    }

    fun scheduleAlarms(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) {
            cancelAlarms(context)
            return
        }

        val startHour = prefs.getInt(KEY_START_HOUR, DEFAULT_START_HOUR)
        val startMinute = prefs.getInt(KEY_START_MINUTE, DEFAULT_START_MINUTE)
        val endHour = prefs.getInt(KEY_END_HOUR, DEFAULT_END_HOUR)
        val endMinute = prefs.getInt(KEY_END_MINUTE, DEFAULT_END_MINUTE)

        if (startHour == endHour && startMinute == endMinute) {
            cancelAlarms(context)
            return
        }

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        // Clean up any legacy dual-alarm PendingIntents from older builds
        cancelAlarm(context, alarmManager, REQUEST_CODE_START)
        cancelAlarm(context, alarmManager, REQUEST_CODE_END)

        val nowMillis = System.currentTimeMillis()
        val nextTriggerMillis = minOf(
            nextTriggerTimeMillis(startHour, startMinute, nowMillis),
            nextTriggerTimeMillis(endHour, endMinute, nowMillis)
        )
        scheduleAlarmAt(context, alarmManager, nextTriggerMillis)
    }

    fun cancelAlarms(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        cancelAlarm(context, alarmManager, REQUEST_CODE_NEXT)
        cancelAlarm(context, alarmManager, REQUEST_CODE_START)
        cancelAlarm(context, alarmManager, REQUEST_CODE_END)
    }

    private fun scheduleAlarmAt(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long
    ) {
        val pendingIntent = buildAlarmPendingIntent(
            context,
            REQUEST_CODE_NEXT,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        if (canScheduleExactAlarms(context)) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val pendingIntent = buildAlarmPendingIntent(
            context,
            requestCode,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        requestCode: Int,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, TimeframeReceiver::class.java).apply {
            action = ACTION_APPLY_TIMEFRAME
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }
}

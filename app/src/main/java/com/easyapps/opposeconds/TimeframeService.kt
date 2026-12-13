package com.easyapps.opposeconds

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

class TimeframeService : Service() {

    companion object {
        const val ACTION_UPDATE_NOTIFICATION = "com.easyapps.opposeconds.ACTION_UPDATE_NOTIFICATION"
        private const val CHANNEL_ID = "timeframe_schedule"
        private const val NOTIFICATION_ID = 2001
    }

    private var isTickReceiverRegistered = false

    private val tickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            val action = intent?.action ?: return
            if (!TimeframeScheduler.isScheduleEnabled(context)) {
                stopSelf()
                return
            }
            TimeframeScheduler.applyScheduleNow(context)
            updateNotification()
            if (action == Intent.ACTION_TIME_CHANGED || action == Intent.ACTION_TIMEZONE_CHANGED) {
                TimeframeScheduler.scheduleAlarms(context)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        registerTickReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (!TimeframeScheduler.isScheduleEnabled(this)) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.action != ACTION_UPDATE_NOTIFICATION) {
            TimeframeScheduler.applyScheduleNow(this)
            TimeframeScheduler.scheduleAlarms(this)
        }
        updateNotification()
        return START_STICKY
    }

    override fun onDestroy() {
        if (isTickReceiverRegistered) {
            try {
                unregisterReceiver(tickReceiver)
            } catch (_: IllegalArgumentException) {
            }
            isTickReceiverRegistered = false
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerTickReceiver() {
        if (isTickReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(tickReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(tickReceiver, filter)
        }
        isTickReceiverRegistered = true
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.schedule_title),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun updateNotification() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val range = TimeframeScheduler.getFormattedScheduleRange(this)
        val statusLabel = if (TimeframeScheduler.isClockSecondsEnabled(this)) {
            getString(R.string.status_on)
        } else {
            getString(R.string.status_off)
        }
        val contentText = if (range != null) {
            "$statusLabel ($range)"
        } else {
            getString(R.string.schedule_notification_active)
        }

        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_schedule_notification)
            .setContentTitle(getString(R.string.schedule_title))
            .setContentText(contentText)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }
}

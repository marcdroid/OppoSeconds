package com.easyapps.opposeconds

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : Activity() {

    private lateinit var toggle: MaterialSwitch
    private lateinit var status: TextView
    private lateinit var permCard: View
    private lateinit var adbText: TextView
    private lateinit var copyButton: Button
    private lateinit var infoButton: MaterialButton
    private lateinit var scheduleArea: View
    private lateinit var toggleArea: View

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isActivityResumed = false
    private var isUpdatingToggle = false

    private val clockSecondsObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            refreshUi()
        }
    }

    private val permissionCheckRunnable = object : Runnable {
        override fun run() {
            if (!isActivityResumed) return
            if (TimeframeScheduler.hasSecureSettingsPermission(this@MainActivity)) {
                TimeframeScheduler.syncServiceAndSchedule(this@MainActivity)
                refreshUi()
            } else {
                mainHandler.postDelayed(this, 1_500L)
            }
        }
    }

    private val adbCommand: String
        get() = "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        toggle = findViewById(R.id.toggle)
        status = findViewById(R.id.status)
        permCard = findViewById(R.id.permCard)
        adbText = findViewById(R.id.adbText)
        copyButton = findViewById(R.id.copyButton)
        infoButton = findViewById(R.id.infoButton)
        scheduleArea = findViewById(R.id.scheduleArea)
        toggleArea = findViewById(R.id.toggleArea)

        adbText.text = adbCommand

        toggle.setOnCheckedChangeListener { _, isChecked ->
            if (!isUpdatingToggle) applySetting(isChecked)
        }

        copyButton.setOnClickListener {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("adb", adbCommand))
            Toast.makeText(this, getString(R.string.toast_copied), Toast.LENGTH_SHORT).show()
        }

        infoButton.setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }

        scheduleArea.setOnClickListener {
            startActivity(Intent(this, TimeframeActivity::class.java))
        }

        toggleArea.setOnClickListener {
            if (toggle.isEnabled) {
                toggle.performClick()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(TimeframeScheduler.KEY_CLOCK_SECONDS),
            false,
            clockSecondsObserver
        )
    }

    override fun onStop() {
        contentResolver.unregisterContentObserver(clockSecondsObserver)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        TimeframeScheduler.seedManualSecondsIfUnset(this)
        TimeframeScheduler.syncServiceAndSchedule(this)
        refreshUi()
    }

    override fun onPause() {
        isActivityResumed = false
        mainHandler.removeCallbacks(permissionCheckRunnable)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            TimeframeScheduler.syncServiceAndSchedule(this)
            refreshUi()
        }
    }

    private fun refreshUi() {
        val granted = TimeframeScheduler.hasSecureSettingsPermission(this)
        toggle.isEnabled = granted
        toggleArea.isEnabled = granted
        isUpdatingToggle = true
        toggle.isChecked = TimeframeScheduler.isClockSecondsEnabled(this)
        isUpdatingToggle = false
        permCard.visibility = if (granted) View.GONE else View.VISIBLE
        if (granted) {
            mainHandler.removeCallbacks(permissionCheckRunnable)
        } else if (isActivityResumed) {
            mainHandler.removeCallbacks(permissionCheckRunnable)
            mainHandler.postDelayed(permissionCheckRunnable, 1_500L)
        }
        status.text = if (!granted) {
            getString(R.string.status_permission_missing)
        } else {
            val baseStatus = if (toggle.isChecked) {
                getString(R.string.status_on)
            } else {
                getString(R.string.status_off)
            }
            val scheduleRange = TimeframeScheduler.getFormattedScheduleRange(this)
            if (scheduleRange != null) "$baseStatus ($scheduleRange)" else baseStatus
        }
    }

    private fun applySetting(enabled: Boolean) {
        if (TimeframeScheduler.setClockSecondsEnabled(this, enabled)) {
            TimeframeScheduler.saveManualSecondsEnabled(this, enabled)
        } else {
            Toast.makeText(this, getString(R.string.status_permission_missing), Toast.LENGTH_LONG).show()
        }
        TimeframeScheduler.refreshServiceNotification(this)
        refreshUi()
    }
}

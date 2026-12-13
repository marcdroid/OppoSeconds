package com.easyapps.opposeconds

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Locale

class TimeframeActivity : AppCompatActivity() {

    private lateinit var scheduleCard: MaterialCardView
    private lateinit var scheduleSwitch: MaterialSwitch
    private lateinit var timeCard: View
    private lateinit var exactAlarmCard: View
    private lateinit var exactAlarmButton: MaterialButton
    private lateinit var bootSettingsCard: View
    private lateinit var appInfoButton: MaterialButton
    private lateinit var closeBootSettingsButton: MaterialButton
    private lateinit var startTimeLayout: LinearLayout
    private lateinit var endTimeLayout: LinearLayout
    private lateinit var startTimeText: TextView
    private lateinit var endTimeText: TextView
    private lateinit var saveButton: MaterialButton
    private lateinit var backButton: MaterialButton

    private var startHour = TimeframeScheduler.DEFAULT_START_HOUR
    private var startMinute = TimeframeScheduler.DEFAULT_START_MINUTE
    private var endHour = TimeframeScheduler.DEFAULT_END_HOUR
    private var endMinute = TimeframeScheduler.DEFAULT_END_MINUTE
    private var isBootHintDismissed = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        if (TimeframeScheduler.isScheduleEnabled(this)) {
            TimeframeScheduler.syncServiceAndSchedule(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_timeframe)

        scheduleCard = findViewById(R.id.scheduleCard)
        scheduleSwitch = findViewById(R.id.scheduleSwitch)
        timeCard = findViewById(R.id.timeCard)
        exactAlarmCard = findViewById(R.id.exactAlarmCard)
        exactAlarmButton = findViewById(R.id.exactAlarmButton)
        bootSettingsCard = findViewById(R.id.bootSettingsCard)
        appInfoButton = findViewById(R.id.appInfoButton)
        closeBootSettingsButton = findViewById(R.id.closeBootSettingsButton)
        startTimeLayout = findViewById(R.id.startTimeLayout)
        endTimeLayout = findViewById(R.id.endTimeLayout)
        startTimeText = findViewById(R.id.startTimeText)
        endTimeText = findViewById(R.id.endTimeText)
        saveButton = findViewById(R.id.saveButton)
        backButton = findViewById(R.id.backButton)

        val prefs = getSharedPreferences(TimeframeScheduler.PREFS_NAME, MODE_PRIVATE)
        val isEnabled = prefs.getBoolean(TimeframeScheduler.KEY_ENABLED, false)
        isBootHintDismissed = prefs.getBoolean(TimeframeScheduler.KEY_BOOT_HINT_DISMISSED, false)
        startHour = prefs.getInt(TimeframeScheduler.KEY_START_HOUR, TimeframeScheduler.DEFAULT_START_HOUR)
        startMinute = prefs.getInt(TimeframeScheduler.KEY_START_MINUTE, TimeframeScheduler.DEFAULT_START_MINUTE)
        endHour = prefs.getInt(TimeframeScheduler.KEY_END_HOUR, TimeframeScheduler.DEFAULT_END_HOUR)
        endMinute = prefs.getInt(TimeframeScheduler.KEY_END_MINUTE, TimeframeScheduler.DEFAULT_END_MINUTE)

        scheduleSwitch.isChecked = isEnabled
        updateTimeViews()
        updateCardVisibility(isEnabled)

        scheduleCard.setOnClickListener {
            scheduleSwitch.isChecked = !scheduleSwitch.isChecked
        }

        scheduleSwitch.setOnCheckedChangeListener { _, checked ->
            updateCardVisibility(checked)
            if (checked) {
                requestNotificationPermissionIfNeeded()
            }
        }

        exactAlarmButton.setOnClickListener {
            openExactAlarmSettings()
        }

        appInfoButton.setOnClickListener {
            openAppInfoSettings()
        }

        closeBootSettingsButton.setOnClickListener {
            isBootHintDismissed = true
            prefs.edit()
                .putBoolean(TimeframeScheduler.KEY_BOOT_HINT_DISMISSED, true)
                .apply()
            bootSettingsCard.visibility = View.GONE
        }

        startTimeLayout.setOnClickListener {
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(startHour)
                .setMinute(startMinute)
                .setTitleText(getString(R.string.schedule_start_time))
                .build()

            picker.addOnPositiveButtonClickListener {
                startHour = picker.hour
                startMinute = picker.minute
                updateTimeViews()
            }
            picker.show(supportFragmentManager, "startTimePicker")
        }

        endTimeLayout.setOnClickListener {
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(endHour)
                .setMinute(endMinute)
                .setTitleText(getString(R.string.schedule_end_time))
                .build()

            picker.addOnPositiveButtonClickListener {
                endHour = picker.hour
                endMinute = picker.minute
                updateTimeViews()
            }
            picker.show(supportFragmentManager, "endTimePicker")
        }

        saveButton.setOnClickListener {
            prefs.edit()
                .putBoolean(TimeframeScheduler.KEY_ENABLED, scheduleSwitch.isChecked)
                .putInt(TimeframeScheduler.KEY_START_HOUR, startHour)
                .putInt(TimeframeScheduler.KEY_START_MINUTE, startMinute)
                .putInt(TimeframeScheduler.KEY_END_HOUR, endHour)
                .putInt(TimeframeScheduler.KEY_END_MINUTE, endMinute)
                .apply()

            TimeframeScheduler.syncServiceAndSchedule(this)
            Toast.makeText(this, getString(R.string.schedule_saved), Toast.LENGTH_SHORT).show()
            finish()
        }

        backButton.setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        updateCardVisibility(scheduleSwitch.isChecked)
        if (TimeframeScheduler.isScheduleEnabled(this)) {
            TimeframeScheduler.syncServiceAndSchedule(this)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openExactAlarmSettings() {
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = "package:$packageName".toUri()
        }
        startActivity(intent)
    }

    private fun openAppInfoSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = "package:$packageName".toUri()
        }
        startActivity(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            updateCardVisibility(scheduleSwitch.isChecked)
        }
    }

    private fun updateCardVisibility(enabled: Boolean) {
        timeCard.visibility = if (enabled) View.VISIBLE else View.GONE
        exactAlarmCard.visibility =
            if (enabled && !TimeframeScheduler.canScheduleExactAlarms(this)) View.VISIBLE else View.GONE
        bootSettingsCard.visibility = if (enabled && !isBootHintDismissed) View.VISIBLE else View.GONE
    }

    private fun updateTimeViews() {
        startTimeText.text = String.format(Locale.getDefault(), "%02d:%02d", startHour, startMinute)
        endTimeText.text = String.format(Locale.getDefault(), "%02d:%02d", endHour, endMinute)
    }
}

package com.kangrio.carserver.activity

import android.os.Bundle
import android.content.SharedPreferences
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.kangrio.carserver.R
import com.kangrio.carserver.datastore.SettingsStore
import com.kangrio.carserver.service.AbrpTelemetryService
import com.kangrio.carserver.util.applySystemBarInsets
import java.text.DateFormat
import java.util.Date

class AppSettingsActivity : AppCompatActivity(), SharedPreferences.OnSharedPreferenceChangeListener {
    private val apiKeyInput: TextInputEditText by lazy { findViewById(R.id.settingsApiKeyInput) }
    private val tokenInput: TextInputEditText by lazy { findViewById(R.id.settingsTokenInput) }
    private val autoStartSwitch: MaterialSwitch by lazy { findViewById(R.id.abrpAutoStartSwitch) }
    private val adbHostInput: TextInputEditText by lazy { findViewById(R.id.adbHostInput) }
    private val adbPortInput: TextInputEditText by lazy { findViewById(R.id.adbPortInput) }
    private val adbHostLayout: TextInputLayout by lazy { findViewById(R.id.adbHostLayout) }
    private val adbPortLayout: TextInputLayout by lazy { findViewById(R.id.adbPortLayout) }
    private val runningStatus: TextView by lazy { findViewById(R.id.abrpRunningStatus) }
    private val otaStatus: TextView by lazy { findViewById(R.id.otaStatus) }
    private val startStopButton: Button by lazy { findViewById(R.id.abrpStartStopButton) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_app_settings)
        findViewById<View>(R.id.appSettings).applySystemBarInsets()

        loadSettings()
        findViewById<View>(R.id.saveSettingsButton).setOnClickListener { saveSettings() }
        startStopButton.setOnClickListener { toggleAbrpTelemetry() }
        SettingsStore.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onDestroy() {
        SettingsStore.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroy()
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (key == SettingsStore.ABRP_RUNNING.name) refreshStatus()
    }

    private fun loadSettings() {
        apiKeyInput.setText(SettingsStore.getValue(SettingsStore.ABRP_API_KEY, ""))
        tokenInput.setText(SettingsStore.getValue(SettingsStore.ABRP_TOKEN, ""))
        autoStartSwitch.isChecked = SettingsStore.getValue(SettingsStore.ABRP_AUTO_START, false)
        adbHostInput.setText(
            SettingsStore.getValue(SettingsStore.SETTINGS_ADB_HOST, SettingsStore.DEFAULT_ADB_HOST)
        )
        adbPortInput.setText(
            SettingsStore.getValue(SettingsStore.SETTINGS_ADB_PORT, SettingsStore.DEFAULT_ADB_PORT)
        )
    }

    private fun refreshStatus() {
        val isRunning = SettingsStore.getValue(SettingsStore.ABRP_RUNNING, false)
        runningStatus.text = "ABRP telemetry: ${if (isRunning) "Running" else "Stopped"}"
        startStopButton.text = if (isRunning) "Stop telemetry" else "Start telemetry"

        val latestVersion = SettingsStore.getValue(SettingsStore.OTA_LATEST_VERSION, "")
        val lastCheckTime = SettingsStore.getValue(SettingsStore.LAST_OTA_CHECK_TIME, 0L)
        val checkedAt = if (lastCheckTime > 0L) {
            DateFormat.getDateTimeInstance().format(Date(lastCheckTime))
        } else {
            "Never checked"
        }
        val versionText = latestVersion.ifBlank { "No version recorded" }
        otaStatus.text = "Latest version: $versionText\nLast checked: $checkedAt"
    }

    private fun toggleAbrpTelemetry() {
        val isRunning = SettingsStore.getValue(SettingsStore.ABRP_RUNNING, false)
        if (isRunning) {
            AbrpTelemetryService.stop(this)
            SettingsStore.setValue(SettingsStore.ABRP_AUTO_START, false)
            autoStartSwitch.isChecked = false
        } else {
            SettingsStore.setValue(
                SettingsStore.ABRP_API_KEY,
                apiKeyInput.text?.toString()?.trim().orEmpty()
            )
            SettingsStore.setValue(
                SettingsStore.ABRP_TOKEN,
                tokenInput.text?.toString()?.trim().orEmpty()
            )
            SettingsStore.setValue(SettingsStore.ABRP_AUTO_START, autoStartSwitch.isChecked)
            autoStartSwitch.isChecked = SettingsStore.getValue(SettingsStore.ABRP_AUTO_START, false)
            AbrpTelemetryService.start(this)
        }
        refreshStatus()
    }

    private fun saveSettings() {
        val host = adbHostInput.text?.toString()?.trim().orEmpty()
        val portText = adbPortInput.text?.toString()?.trim().orEmpty()
        val port = portText.toIntOrNull()

        adbHostLayout.error = null
        adbPortLayout.error = null
        var valid = true

        if (host.isBlank()) {
            adbHostLayout.error = "Enter a host"
            valid = false
        }
        if (port == null || port !in 1..65535) {
            adbPortLayout.error = "Enter a port from 1 to 65535"
            valid = false
        }
        if (!valid) return

        SettingsStore.setValue(SettingsStore.ABRP_API_KEY, apiKeyInput.text?.toString()?.trim().orEmpty())
        SettingsStore.setValue(SettingsStore.ABRP_TOKEN, tokenInput.text?.toString()?.trim().orEmpty())
        SettingsStore.setValue(SettingsStore.ABRP_AUTO_START, autoStartSwitch.isChecked)
        SettingsStore.setValue(SettingsStore.SETTINGS_ADB_HOST, host)
        SettingsStore.setValue(SettingsStore.SETTINGS_ADB_PORT, port.toString())

        Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
        refreshStatus()
    }
}

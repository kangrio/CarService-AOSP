package com.kangrio.carserver.activity

import android.os.Bundle
import android.content.SharedPreferences
import android.hardware.display.DisplayManager
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.MaterialAutoCompleteTextView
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
    private val mapsAutoOpenSwitch: MaterialSwitch by lazy { findViewById(R.id.mapsAutoOpenSwitch) }
    private val mapsAutoStartOnBootSwitch: MaterialSwitch by lazy { findViewById(R.id.mapsAutoStartOnBootSwitch) }
    private val adbHostInput: TextInputEditText by lazy { findViewById(R.id.adbHostInput) }
    private val adbPortInput: TextInputEditText by lazy { findViewById(R.id.adbPortInput) }
    private val instrumentDisplayIdInput: MaterialAutoCompleteTextView by lazy { findViewById(R.id.instrumentDisplayIdInput) }
    private val adbHostLayout: TextInputLayout by lazy { findViewById(R.id.adbHostLayout) }
    private val adbPortLayout: TextInputLayout by lazy { findViewById(R.id.adbPortLayout) }
    private val instrumentDisplayIdLayout: TextInputLayout by lazy { findViewById(R.id.instrumentDisplayIdLayout) }
    private val runningStatus: TextView by lazy { findViewById(R.id.abrpRunningStatus) }
    private val otaStatus: TextView by lazy { findViewById(R.id.otaStatus) }
    private val startStopButton: Button by lazy { findViewById(R.id.abrpStartStopButton) }
    private var instrumentDisplayIds: List<Int> = emptyList()
    private var selectedInstrumentDisplayId: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_app_settings)
        setupInsets()
        setupAbrpSection()
        setupInstrumentDisplaySection()
        setupWirelessAdbSection()
        setupServiceAndUpdatesSection()
        setupSaveButton()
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

    private fun setupInsets() {
        findViewById<View>(R.id.appSettings).applySystemBarInsets()
    }

    private fun setupAbrpSection() {
        apiKeyInput.setText(SettingsStore.getValue(SettingsStore.ABRP_API_KEY, ""))
        tokenInput.setText(SettingsStore.getValue(SettingsStore.ABRP_TOKEN, ""))
        autoStartSwitch.isChecked = SettingsStore.getValue(SettingsStore.ABRP_AUTO_START, false)
        startStopButton.setOnClickListener { toggleAbrpTelemetry() }
    }

    private fun setupInstrumentDisplaySection() {
        mapsAutoOpenSwitch.isChecked = SettingsStore.getValue(
            SettingsStore.MAPS_AUTO_OPEN,
            SettingsStore.DEFAULT_MAPS_AUTO_OPEN
        )
        mapsAutoStartOnBootSwitch.isChecked = SettingsStore.getValue(
            SettingsStore.MAPS_AUTO_START_ON_BOOT,
            SettingsStore.DEFAULT_MAPS_AUTO_START_ON_BOOT
        )
        loadInstrumentDisplays()
        instrumentDisplayIdInput.threshold = 0
        instrumentDisplayIdInput.setOnClickListener { instrumentDisplayIdInput.showDropDown() }
        instrumentDisplayIdInput.setOnItemClickListener { _, _, position, _ ->
            selectedInstrumentDisplayId = instrumentDisplayIds.getOrNull(position)
        }
    }

    private fun setupWirelessAdbSection() {
        adbHostInput.setText(
            SettingsStore.getValue(SettingsStore.SETTINGS_ADB_HOST, SettingsStore.DEFAULT_ADB_HOST)
        )
        adbPortInput.setText(
            SettingsStore.getValue(SettingsStore.SETTINGS_ADB_PORT, SettingsStore.DEFAULT_ADB_PORT)
        )
    }

    private fun setupServiceAndUpdatesSection() {
        refreshStatus()
    }

    private fun setupSaveButton() {
        findViewById<View>(R.id.saveSettingsButton).setOnClickListener { saveSettings() }
    }

    private fun loadInstrumentDisplays() {
        val savedDisplayId = SettingsStore.getValue(
            SettingsStore.INSTRUMENT_DISPLAY_ID,
            SettingsStore.DEFAULT_INSTRUMENT_DISPLAY_ID
        )
        selectedInstrumentDisplayId = savedDisplayId

        val displays = getSystemService(DisplayManager::class.java).displays.toList()
        val savedDisplayAvailable = displays.any { it.displayId == savedDisplayId }
        instrumentDisplayIds = buildList {
            if (!savedDisplayAvailable) add(savedDisplayId)
            addAll(displays.map { it.displayId })
        }
        val labels = instrumentDisplayIds.map { id ->
            val display = displays.firstOrNull { it.displayId == id }
            if (display == null) "Display $id (unavailable)" else "${display.name} (ID $id)"
        }
        instrumentDisplayIdInput.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, labels))
        val selectedIndex = instrumentDisplayIds.indexOf(savedDisplayId)
        if (selectedIndex >= 0) instrumentDisplayIdInput.setText(labels[selectedIndex], false)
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
        val instrumentDisplayId = selectedInstrumentDisplayId

        adbHostLayout.error = null
        adbPortLayout.error = null
        instrumentDisplayIdLayout.error = null
        var valid = true

        if (host.isBlank()) {
            adbHostLayout.error = "Enter a host"
            valid = false
        }
        if (port == null || port !in 1..65535) {
            adbPortLayout.error = "Enter a port from 1 to 65535"
            valid = false
        }
        if (instrumentDisplayId == null || instrumentDisplayId < 0) {
            instrumentDisplayIdLayout.error = "Select a display"
            valid = false
        }
        if (!valid) return

        saveAbrpSection()
        saveWirelessAdbSection(host, port ?: return)
        saveInstrumentDisplaySection(instrumentDisplayId ?: return)

        Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
        refreshStatus()
    }

    private fun saveAbrpSection() {
        SettingsStore.setValue(SettingsStore.ABRP_API_KEY, apiKeyInput.text?.toString()?.trim().orEmpty())
        SettingsStore.setValue(SettingsStore.ABRP_TOKEN, tokenInput.text?.toString()?.trim().orEmpty())
        SettingsStore.setValue(SettingsStore.ABRP_AUTO_START, autoStartSwitch.isChecked)
    }

    private fun saveWirelessAdbSection(host: String, port: Int) {
        SettingsStore.setValue(SettingsStore.SETTINGS_ADB_HOST, host)
        SettingsStore.setValue(SettingsStore.SETTINGS_ADB_PORT, port.toString())
    }

    private fun saveInstrumentDisplaySection(displayId: Int) {
        SettingsStore.setValue(SettingsStore.INSTRUMENT_DISPLAY_ID, displayId)
        SettingsStore.setValue(SettingsStore.MAPS_AUTO_OPEN, mapsAutoOpenSwitch.isChecked)
        SettingsStore.setValue(SettingsStore.MAPS_AUTO_START_ON_BOOT, mapsAutoStartOnBootSwitch.isChecked)
    }
}

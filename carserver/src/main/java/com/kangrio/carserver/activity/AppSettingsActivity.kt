package com.kangrio.carserver.activity

import android.os.Bundle
import android.content.SharedPreferences
import android.hardware.display.DisplayManager
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.TextView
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
import com.kangrio.carserver.util.NavigationSpeech
import com.kangrio.carserver.util.WirelessAdbManager
import java.text.DateFormat
import java.util.Date

class AppSettingsActivity : AppCompatActivity(), SharedPreferences.OnSharedPreferenceChangeListener {
    private val apiKeyInput: TextInputEditText by lazy { findViewById(R.id.settingsApiKeyInput) }
    private val tokenInput: TextInputEditText by lazy { findViewById(R.id.settingsTokenInput) }
    private val autoStartSwitch: MaterialSwitch by lazy { findViewById(R.id.abrpAutoStartSwitch) }
    private val mapsAutoOpenSwitch: MaterialSwitch by lazy { findViewById(R.id.mapsAutoOpenSwitch) }
    private val mapsAutoStartOnBootSwitch: MaterialSwitch by lazy { findViewById(R.id.mapsAutoStartOnBootSwitch) }
    private val mapsNavigationSpeechSwitch: MaterialSwitch by lazy { findViewById(R.id.mapsNavigationSpeechSwitch) }
    private val mapsSpeechLanguageInput: MaterialAutoCompleteTextView by lazy { findViewById(R.id.mapsNavigationSpeechLanguageInput) }
    private val mapsSpeechEngineInput: MaterialAutoCompleteTextView by lazy { findViewById(R.id.mapsNavigationSpeechEngineInput) }
    private val mapsSpeechDelayInput: MaterialAutoCompleteTextView by lazy { findViewById(R.id.mapsNavigationSpeechDelayInput) }
    private val mapsSpeechRateInput: MaterialAutoCompleteTextView by lazy { findViewById(R.id.mapsNavigationSpeechRateInput) }
    private val navigationSpeechEnvironmentStatus: TextView by lazy { findViewById(R.id.navigationSpeechEnvironmentStatus) }
    private val testNavigationSpeechButton: Button by lazy { findViewById(R.id.testNavigationSpeechButton) }
    private val adbHostInput: TextInputEditText by lazy { findViewById(R.id.adbHostInput) }
    private val adbPortInput: TextInputEditText by lazy { findViewById(R.id.adbPortInput) }
    private val testWirelessAdbButton: Button by lazy { findViewById(R.id.testWirelessAdbButton) }
    private val wirelessAdbTestStatus: TextView by lazy { findViewById(R.id.wirelessAdbTestStatus) }
    private val instrumentDisplayIdInput: MaterialAutoCompleteTextView by lazy { findViewById(R.id.instrumentDisplayIdInput) }
    private val adbHostLayout: TextInputLayout by lazy { findViewById(R.id.adbHostLayout) }
    private val adbPortLayout: TextInputLayout by lazy { findViewById(R.id.adbPortLayout) }
    private val runningStatus: TextView by lazy { findViewById(R.id.abrpRunningStatus) }
    private val otaStatus: TextView by lazy { findViewById(R.id.otaStatus) }
    private val startStopButton: Button by lazy { findViewById(R.id.abrpStartStopButton) }
    private var instrumentDisplayIds: List<Int> = emptyList()
    private val speechLanguages = listOf("system", "en", "th", "zh", "ja", "ko", "fr", "de", "es", "it", "pt", "ru", "in", "vi")
    private var speechLanguageOptions: List<Pair<String, String>> = emptyList()
    private var speechEngineOptions: List<Pair<String, String>> = emptyList()
    private val speechDelayOptions = listOf(0 to "No delay", 3 to "3 seconds", 5 to "5 seconds", 10 to "10 seconds")
    private val speechRateOptions = listOf(80 to "Slow", 100 to "Normal", 120 to "Fast", 150 to "Fastest")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_app_settings)
        setupInsets()
        setupAbrpSection()
        setupInstrumentDisplaySection()
        setupWirelessAdbSection()
        setupServiceAndUpdatesSection()
        SettingsStore.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onDestroy() {
        SettingsStore.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroy()
        NavigationSpeech.stopTestSpeech()
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (key == SettingsStore.SETTINGS_ABRP_RUNNING.name) refreshStatus()
    }

    private fun setupInsets() {
        findViewById<View>(R.id.appSettings).applySystemBarInsets()
    }

    private fun setupAbrpSection() {
        apiKeyInput.setText(SettingsStore.getValue(SettingsStore.SETTINGS_ABRP_API_KEY, ""))
        tokenInput.setText(SettingsStore.getValue(SettingsStore.SETTINGS_ABRP_TOKEN, ""))
        autoStartSwitch.isChecked = SettingsStore.getValue(SettingsStore.SETTINGS_ABRP_AUTO_START, false)
        watchText(apiKeyInput) { SettingsStore.setValue(SettingsStore.SETTINGS_ABRP_API_KEY, it) }
        watchText(tokenInput) { SettingsStore.setValue(SettingsStore.SETTINGS_ABRP_TOKEN, it) }
        autoStartSwitch.setOnCheckedChangeListener { _, checked ->
            SettingsStore.setValue(SettingsStore.SETTINGS_ABRP_AUTO_START, checked)
        }
        startStopButton.setOnClickListener { toggleAbrpTelemetry() }
    }

    private fun setupInstrumentDisplaySection() {
        mapsAutoOpenSwitch.isChecked = SettingsStore.getValue(
            SettingsStore.SETTINGS_MAPS_AUTO_OPEN,
            SettingsStore.DEFAULT_MAPS_AUTO_OPEN
        )
        mapsAutoStartOnBootSwitch.isChecked = SettingsStore.getValue(
            SettingsStore.SETTINGS_MAPS_AUTO_START_ON_BOOT,
            SettingsStore.DEFAULT_MAPS_AUTO_START_ON_BOOT
        )
        mapsNavigationSpeechSwitch.isChecked = SettingsStore.getValue(
            SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_ENABLED,
            SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_ENABLED
        )
        mapsAutoOpenSwitch.setOnCheckedChangeListener { _, checked ->
            SettingsStore.setValue(SettingsStore.SETTINGS_MAPS_AUTO_OPEN, checked)
        }
        mapsAutoStartOnBootSwitch.setOnCheckedChangeListener { _, checked ->
            SettingsStore.setValue(SettingsStore.SETTINGS_MAPS_AUTO_START_ON_BOOT, checked)
        }
        mapsNavigationSpeechSwitch.setOnCheckedChangeListener { _, checked ->
            SettingsStore.setValue(SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_ENABLED, checked)
        }
        val savedLanguage = SettingsStore.getValue(
            SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_LANGUAGE,
            SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_LANGUAGE
        ).takeIf { value -> speechLanguages.any { it == value } } ?: "system"
        speechLanguageOptions = speechLanguages.map { code ->
            code to when (code) {
                "system" -> "System language"
                else -> java.util.Locale.forLanguageTag(code).getDisplayLanguage(java.util.Locale.forLanguageTag(code))
            }
        }
        val languageLabels = speechLanguageOptions.map { it.second }
        mapsSpeechLanguageInput.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, languageLabels))
        mapsSpeechLanguageInput.setText(languageLabels[speechLanguages.indexOf(savedLanguage)], false)
        mapsSpeechLanguageInput.threshold = 0
        mapsSpeechLanguageInput.setOnClickListener { mapsSpeechLanguageInput.showDropDown() }
        mapsSpeechLanguageInput.setOnItemClickListener { _, _, position, _ ->
            speechLanguageOptions.getOrNull(position)?.first?.let {
                SettingsStore.setValue(SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_LANGUAGE, it)
            }
        }
        loadSpeechEngines()
        testNavigationSpeechButton.setOnClickListener { testNavigationSpeech() }
        setupSpeechChoice(
            mapsSpeechDelayInput,
            speechDelayOptions.map { it.second },
            speechDelayOptions.indexOfFirst {
                it.first == SettingsStore.getValue(
                    SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_DELAY_SECONDS,
                    SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_DELAY_SECONDS
                )
            }
        )
        setupSpeechChoice(
            mapsSpeechRateInput,
            speechRateOptions.map { it.second },
            speechRateOptions.indexOfFirst {
                it.first == SettingsStore.getValue(
                    SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_RATE_PERCENT,
                    SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_RATE_PERCENT
                )
            }
        )
        loadInstrumentDisplays()
        instrumentDisplayIdInput.threshold = 0
        instrumentDisplayIdInput.setOnClickListener { instrumentDisplayIdInput.showDropDown() }
        instrumentDisplayIdInput.setOnItemClickListener { _, _, position, _ ->
            instrumentDisplayIds.getOrNull(position)?.let {
                SettingsStore.setValue(SettingsStore.SETTINGS_INSTRUMENT_DISPLAY_ID, it)
            }
        }
    }

    private fun setupWirelessAdbSection() {
        adbHostInput.setText(
            SettingsStore.getValue(SettingsStore.SETTINGS_ADB_HOST, SettingsStore.DEFAULT_ADB_HOST)
        )
        adbPortInput.setText(
            SettingsStore.getValue(SettingsStore.SETTINGS_ADB_PORT, SettingsStore.DEFAULT_ADB_PORT)
        )
        watchText(adbHostInput) { host ->
            adbHostLayout.error = if (host.isBlank()) "Enter a host" else null
            if (host.isNotBlank()) SettingsStore.setValue(SettingsStore.SETTINGS_ADB_HOST, host)
        }
        watchText(adbPortInput) { text ->
            val port = text.toIntOrNull()
            adbPortLayout.error = if (port == null || port !in 1..65535) {
                "Enter a port from 1 to 65535"
            } else {
                SettingsStore.setValue(SettingsStore.SETTINGS_ADB_PORT, port.toString())
                null
            }
        }
        testWirelessAdbButton.setOnClickListener {
            val host = adbHostInput.text?.toString()?.trim().orEmpty()
            val port = adbPortInput.text?.toString()?.trim()?.toIntOrNull()
            if (host.isBlank() || port == null || port !in 1..65535) {
                wirelessAdbTestStatus.text = "Enter a valid host and port first."
                return@setOnClickListener
            }
            testWirelessAdbButton.isEnabled = false
            wirelessAdbTestStatus.text = "Testing Wireless ADB connection…"
            WirelessAdbManager.testConnection(host, port) { _, message ->
                wirelessAdbTestStatus.text = message
                testWirelessAdbButton.isEnabled = true
            }
        }
    }

    private fun watchText(input: TextInputEditText, onTextChanged: (String) -> Unit) {
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                onTextChanged(s?.toString()?.trim().orEmpty())
            }
        })
    }

    private fun setupSpeechChoice(input: MaterialAutoCompleteTextView, labels: List<String>, selectedIndex: Int) {
        input.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, labels))
        input.setText(labels.getOrElse(selectedIndex) { labels.first() }, false)
        input.threshold = 0
        input.setOnClickListener { input.showDropDown() }
        input.setOnItemClickListener { _, _, position, _ ->
            when (input.id) {
                R.id.mapsNavigationSpeechDelayInput -> speechDelayOptions.getOrNull(position)?.first?.let {
                    SettingsStore.setValue(SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_DELAY_SECONDS, it)
                }
                R.id.mapsNavigationSpeechRateInput -> speechRateOptions.getOrNull(position)?.first?.let {
                    SettingsStore.setValue(SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_RATE_PERCENT, it)
                }
            }
        }
    }

    private fun loadSpeechEngines() {
        val savedEngine = SettingsStore.getValue(
            SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_ENGINE,
            SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_ENGINE
        )
        val installed = NavigationSpeech.getInstalledSpeechEngines(this)
        speechEngineOptions = buildList {
            add(SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_ENGINE to "System default")
            addAll(installed)
            if (savedEngine != SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_ENGINE && installed.none { it.first == savedEngine }) {
                add(savedEngine to "$savedEngine (unavailable)")
            }
        }
        val labels = speechEngineOptions.map { it.second }
        val selectedIndex = speechEngineOptions.indexOfFirst { it.first == savedEngine }.coerceAtLeast(0)
        mapsSpeechEngineInput.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, labels))
        mapsSpeechEngineInput.setText(labels[selectedIndex], false)
        mapsSpeechEngineInput.threshold = 0
        mapsSpeechEngineInput.setOnClickListener { mapsSpeechEngineInput.showDropDown() }
        mapsSpeechEngineInput.setOnItemClickListener { _, _, position, _ ->
            speechEngineOptions.getOrNull(position)?.first?.let {
                SettingsStore.setValue(SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_ENGINE, it)
            }
        }
    }

    private fun testNavigationSpeech() {
        testNavigationSpeechButton.isEnabled = false
        navigationSpeechEnvironmentStatus.text = "Checking text-to-speech engine..."
        val languageCode = speechLanguageOptions
            .firstOrNull { it.second == mapsSpeechLanguageInput.text?.toString() }
            ?.first ?: SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_LANGUAGE
        val selectedEnginePackage = speechEngineOptions
            .firstOrNull { it.second == mapsSpeechEngineInput.text?.toString() }
            ?.first?.takeIf { it != SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_ENGINE }
        val ratePercent = speechRateOptions
            .firstOrNull { it.second == mapsSpeechRateInput.text?.toString() }
            ?.first ?: SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_RATE_PERCENT
        NavigationSpeech.testSpeech(this, languageCode, selectedEnginePackage, ratePercent) { message, isChecking ->
            if (isFinishing || isDestroyed) return@testSpeech
            navigationSpeechEnvironmentStatus.text = message
            testNavigationSpeechButton.isEnabled = !isChecking
        }
    }

    private fun setupServiceAndUpdatesSection() {
        refreshStatus()
    }

    private fun loadInstrumentDisplays() {
        val savedDisplayId = SettingsStore.getValue(
            SettingsStore.SETTINGS_INSTRUMENT_DISPLAY_ID,
            SettingsStore.DEFAULT_INSTRUMENT_DISPLAY_ID
        )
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
        val isRunning = SettingsStore.getValue(SettingsStore.SETTINGS_ABRP_RUNNING, false)
        runningStatus.text = "ABRP telemetry: ${if (isRunning) "Running" else "Stopped"}"
        startStopButton.text = if (isRunning) "Stop telemetry" else "Start telemetry"

        val latestVersion = SettingsStore.getValue(SettingsStore.SETTINGS_OTA_LATEST_VERSION, "")
        val lastCheckTime = SettingsStore.getValue(SettingsStore.SETTINGS_LAST_OTA_CHECK_TIME, 0L)
        val checkedAt = if (lastCheckTime > 0L) {
            DateFormat.getDateTimeInstance().format(Date(lastCheckTime))
        } else {
            "Never checked"
        }
        val versionText = latestVersion.ifBlank { "No version recorded" }
        otaStatus.text = "Latest version: $versionText\nLast checked: $checkedAt"
    }

    private fun toggleAbrpTelemetry() {
        val isRunning = SettingsStore.getValue(SettingsStore.SETTINGS_ABRP_RUNNING, false)
        if (isRunning) {
            AbrpTelemetryService.stop(this)
            SettingsStore.setValue(SettingsStore.SETTINGS_ABRP_AUTO_START, false)
            autoStartSwitch.isChecked = false
        } else {
            SettingsStore.setValue(
                SettingsStore.SETTINGS_ABRP_API_KEY,
                apiKeyInput.text?.toString()?.trim().orEmpty()
            )
            SettingsStore.setValue(
                SettingsStore.SETTINGS_ABRP_TOKEN,
                tokenInput.text?.toString()?.trim().orEmpty()
            )
            SettingsStore.setValue(SettingsStore.SETTINGS_ABRP_AUTO_START, autoStartSwitch.isChecked)
            autoStartSwitch.isChecked = SettingsStore.getValue(SettingsStore.SETTINGS_ABRP_AUTO_START, false)
            AbrpTelemetryService.start(this)
        }
        refreshStatus()
    }
}

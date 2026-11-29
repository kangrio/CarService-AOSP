package com.kangrio.carserver.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object SettingsStore : DataStoreBase("settings") {
    val SETTINGS_ABRP_API_KEY = stringPreferencesKey("settings_abrp_api_key")
    val SETTINGS_ABRP_TOKEN = stringPreferencesKey("settings_abrp_token")
    val SETTINGS_ABRP_RUNNING = booleanPreferencesKey("settings_abrp_running")
    val SETTINGS_ABRP_AUTO_START = booleanPreferencesKey("settings_abrp_auto_start")

    val SETTINGS_LAST_OTA_CHECK_TIME = longPreferencesKey("settings_last_ota_check_time")
    val SETTINGS_OTA_LATEST_VERSION = stringPreferencesKey("settings_ota_latest_version")

    val SETTINGS_ADB_HOST = stringPreferencesKey("settings_adb_host")
    val SETTINGS_ADB_PORT = stringPreferencesKey("settings_adb_port")
    val SETTINGS_INSTRUMENT_DISPLAY_ID = intPreferencesKey("settings_instrument_display_id")
    val SETTINGS_MAPS_AUTO_OPEN = booleanPreferencesKey("settings_maps_auto_open")
    val SETTINGS_MAPS_AUTO_START_ON_BOOT = booleanPreferencesKey("settings_maps_auto_start_on_boot")
    val SETTINGS_MAPS_NAVIGATION_SPEECH_ENABLED = booleanPreferencesKey("settings_maps_navigation_speech_enabled")
    val SETTINGS_MAPS_NAVIGATION_SPEECH_LANGUAGE = stringPreferencesKey("settings_maps_navigation_speech_language")
    val SETTINGS_MAPS_NAVIGATION_SPEECH_ENGINE = stringPreferencesKey("settings_maps_navigation_speech_engine")
    val SETTINGS_MAPS_NAVIGATION_SPEECH_DELAY_SECONDS = intPreferencesKey("settings_maps_navigation_speech_delay_seconds")
    val SETTINGS_MAPS_NAVIGATION_SPEECH_RATE_PERCENT = intPreferencesKey("settings_maps_navigation_speech_rate_percent")

    const val DEFAULT_ADB_HOST = "localhost"
    const val DEFAULT_ADB_PORT = "5555"
    const val DEFAULT_INSTRUMENT_DISPLAY_ID = 0
    const val DEFAULT_MAPS_AUTO_OPEN = false
    const val DEFAULT_MAPS_AUTO_START_ON_BOOT = false
    const val DEFAULT_MAPS_NAVIGATION_SPEECH_ENABLED = false
    const val DEFAULT_MAPS_NAVIGATION_SPEECH_LANGUAGE = "system"
    const val DEFAULT_MAPS_NAVIGATION_SPEECH_ENGINE = "system"
    const val DEFAULT_MAPS_NAVIGATION_SPEECH_DELAY_SECONDS = 5
    const val DEFAULT_MAPS_NAVIGATION_SPEECH_RATE_PERCENT = 100

    override fun init(context: Context) {
        super.init(context)
        setValue(SETTINGS_ABRP_AUTO_START, getValue(SETTINGS_ABRP_AUTO_START, false))
        setValue(SETTINGS_ADB_HOST, getValue(SETTINGS_ADB_HOST, DEFAULT_ADB_HOST))
        setValue(SETTINGS_ADB_PORT, getValue(SETTINGS_ADB_PORT, DEFAULT_ADB_PORT))
    }
}

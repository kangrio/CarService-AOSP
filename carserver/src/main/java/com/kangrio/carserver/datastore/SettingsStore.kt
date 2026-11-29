package com.kangrio.carserver.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object SettingsStore : DataStoreBase("settings") {
    val ABRP_API_KEY = stringPreferencesKey("settings_abrp_api_key")
    val ABRP_TOKEN = stringPreferencesKey("settings_abrp_token")
    val ABRP_RUNNING = booleanPreferencesKey("settings_abrp_running")
    val ABRP_AUTO_START = booleanPreferencesKey("settings_abrp_auto_start")

    val LAST_OTA_CHECK_TIME = longPreferencesKey("settings_last_ota_check_time")
    val OTA_LATEST_VERSION = stringPreferencesKey("settings_ota_latest_version")

    val SETTINGS_ADB_HOST = stringPreferencesKey("settings_adb_host")
    val SETTINGS_ADB_PORT = stringPreferencesKey("settings_adb_port")
    val INSTRUMENT_DISPLAY_ID = intPreferencesKey("settings_instrument_display_id")
    val MAPS_AUTO_OPEN = booleanPreferencesKey("settings_maps_auto_open")
    val MAPS_AUTO_START_ON_BOOT = booleanPreferencesKey("settings_maps_auto_start_on_boot")

    const val DEFAULT_ADB_HOST = "localhost"
    const val DEFAULT_ADB_PORT = "5555"
    const val DEFAULT_INSTRUMENT_DISPLAY_ID = 0
    const val DEFAULT_MAPS_AUTO_OPEN = false
    const val DEFAULT_MAPS_AUTO_START_ON_BOOT = false

    override fun init(context: Context) {
        super.init(context)
        setValue(ABRP_AUTO_START, getValue(ABRP_AUTO_START, false))
        setValue(SETTINGS_ADB_HOST, getValue(SETTINGS_ADB_HOST, DEFAULT_ADB_HOST))
        setValue(SETTINGS_ADB_PORT, getValue(SETTINGS_ADB_PORT, DEFAULT_ADB_PORT))
    }
}

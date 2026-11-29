package com.kangrio.carserver.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kangrio.carserver.datastore.SettingsStore
import com.kangrio.carserver.util.LogUtils
import com.kangrio.carserver.util.WirelessAdbManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AwakeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in ACTION_FILTER) return
        LogUtils.d("AwakeReceiver", "onReceive:action=$action")

        if (action != Intent.ACTION_BOOT_COMPLETED || context == null) return
        if (!SettingsStore.getValue(
                SettingsStore.SETTINGS_MAPS_AUTO_START_ON_BOOT,
                SettingsStore.DEFAULT_MAPS_AUTO_START_ON_BOOT
            )
        ) return

        val displayId = SettingsStore.getValue(
            SettingsStore.SETTINGS_INSTRUMENT_DISPLAY_ID,
            SettingsStore.DEFAULT_INSTRUMENT_DISPLAY_ID
        )
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WirelessAdbManager.executeShellCommandAndWait(
                    "am start --display $displayId -n $MAPS_PACKAGE/$MAPS_ACTIVITY"
                )
            } catch (e: Exception) {
                LogUtils.e("AwakeReceiver", "Failed to start Maps after boot", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val MAPS_PACKAGE = "com.google.android.apps.maps"
        private const val MAPS_ACTIVITY = "com.google.android.maps.LimitedMapsActivity"

        val ACTION_FILTER = arrayOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_POWER_CONNECTED
        )
    }
}
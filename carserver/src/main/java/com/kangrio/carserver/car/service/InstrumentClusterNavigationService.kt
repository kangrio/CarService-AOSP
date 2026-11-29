package com.kangrio.carserver.car.service

import android.car.navigation.CarNavigationInstrumentCluster
import android.os.Bundle
import android.os.Binder
import com.kangrio.carserver.App
import com.kangrio.carserver.util.LogUtils
import com.kangrio.carserver.util.TAG
import com.kangrio.carserver.datastore.SettingsStore
import com.kangrio.carserver.util.WirelessAdbManager
import com.kangrio.carserver.util.NavigationSpeech
import com.google.protobuf.CodedInputStream
import java.io.IOException

class InstrumentClusterNavigationService {
    private var lastNavigationState: ByteArray? = null

    lateinit var carNavigationInstrumentCluster: CarNavigationInstrumentCluster

    fun getInstrumentClusterInfo(): CarNavigationInstrumentCluster {
        LogUtils.i(TAG, "getInstrumentClusterInfo")

        if (::carNavigationInstrumentCluster.isInitialized) return carNavigationInstrumentCluster
        carNavigationInstrumentCluster = CarNavigationInstrumentCluster.createCluster(1000)
        return carNavigationInstrumentCluster
    }

    @Synchronized
    fun onNavigationStateChanged(bundle: Bundle?) {
        if (!isGoogleMapsCaller()) {
            LogUtils.w(TAG, "Ignored navigation update from a non-Maps caller")
            return
        }

        val navigationState = bundle?.getByteArray(NAV_STATE_PROTO_BUNDLE_KEY)
        val wasNavigating = lastNavigationState?.let(::hasNavigationSteps) == true
        lastNavigationState = navigationState?.copyOf()
        val isNavigating = navigationState?.let(::hasNavigationSteps) == true
        LogUtils.i(TAG, "onNavigationStateChanged navigating=$isNavigating")

        if (!isNavigating || wasNavigating) {
            return
        }
        if (SettingsStore.getValue(
                SettingsStore.SETTINGS_MAPS_NAVIGATION_SPEECH_ENABLED,
                SettingsStore.DEFAULT_MAPS_NAVIGATION_SPEECH_ENABLED
            )
        ) {
            navigationState?.let {
                NavigationSpeech.speakWhenNavigationStarts(App.getAppContext(), it)
            }
        }
        if (!SettingsStore.getValue(SettingsStore.SETTINGS_MAPS_AUTO_OPEN, SettingsStore.DEFAULT_MAPS_AUTO_OPEN)) {
            return
        }

        try {
            val displayId = SettingsStore.getValue(
                SettingsStore.SETTINGS_INSTRUMENT_DISPLAY_ID,
                SettingsStore.DEFAULT_INSTRUMENT_DISPLAY_ID
            )
            WirelessAdbManager.executeShellCommand(
                "am start --display $displayId -n $MAPS_PACKAGE/$MAPS_ACTIVITY"
            )
            LogUtils.i(TAG, "Requested Maps navigation activity on displayId=$displayId via Wireless ADB")
        } catch (e: Exception) {
            LogUtils.e(TAG, "Failed to request Maps navigation activity via Wireless ADB", e)
        }
    }

    private fun isGoogleMapsCaller(): Boolean {
        return try {
            val callingPackages = App.getAppContext().packageManager
                .getPackagesForUid(Binder.getCallingUid())
                .orEmpty()
            MAPS_PACKAGE in callingPackages
        } catch (e: Exception) {
            LogUtils.w(TAG, "Unable to verify navigation caller", e)
            false
        }
    }

    private fun hasNavigationSteps(bytes: ByteArray): Boolean {
        return try {
            val input = CodedInputStream.newInstance(bytes)
            while (true) {
                val tag = input.readTag()
                if (tag == 0) return false
                // NavigationStateProto.steps is repeated field 1 (length-delimited).
                if (tag == NAVIGATION_STEPS_TAG) return true
                if (!input.skipField(tag)) return false
            }
            false
        } catch (e: IOException) {
            LogUtils.w(TAG, "Invalid navigation state protobuf", e)
            false
        }
    }

    private companion object {
        const val NAV_STATE_PROTO_BUNDLE_KEY = "navstate2"
        const val NAVIGATION_STEPS_TAG = 10
        const val MAPS_PACKAGE = "com.google.android.apps.maps"
        const val MAPS_ACTIVITY = "com.google.android.maps.LimitedMapsActivity"
    }
}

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
import android.car.cluster.navigation.NavigationState.NavigationStateProto
import com.google.protobuf.InvalidProtocolBufferException

class InstrumentClusterNavigationService {
    private var lastNavigationState: NavigationStateProto? = null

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

        val navigationState = try {
            bundle?.getByteArray(NAV_STATE_PROTO_BUNDLE_KEY)?.let(NavigationStateProto::parseFrom)
        } catch (e: InvalidProtocolBufferException) {
            LogUtils.w(TAG, "Invalid navigation state protobuf", e)
            null
        }
        val wasNavigating = lastNavigationState?.stepsCount?.let { it > 0 } == true
        lastNavigationState = navigationState
        val isNavigating = navigationState?.stepsCount?.let { it > 0 } == true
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

    private companion object {
        const val NAV_STATE_PROTO_BUNDLE_KEY = "navstate2"
        const val MAPS_PACKAGE = "com.google.android.apps.maps"
        const val MAPS_ACTIVITY = "com.google.android.maps.LimitedMapsActivity"
    }
}

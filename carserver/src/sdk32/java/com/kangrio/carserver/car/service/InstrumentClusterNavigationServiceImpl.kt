package com.kangrio.carserver.car.service

import android.car.cluster.renderer.IInstrumentClusterNavigation
import android.car.navigation.CarNavigationInstrumentCluster
import android.os.Bundle
import com.kangrio.carserver.util.LogUtils
import com.kangrio.carserver.util.TAG

class InstrumentClusterNavigationServiceImpl(val instrumentClusterNavigationService: InstrumentClusterNavigationService) : IInstrumentClusterNavigation.Stub() {
    override fun getInstrumentClusterInfo(): CarNavigationInstrumentCluster {
        return instrumentClusterNavigationService.getInstrumentClusterInfo()
    }

    override fun onNavigationStateChanged(bundle: Bundle?) {
        instrumentClusterNavigationService.onNavigationStateChanged(bundle)
    }
}
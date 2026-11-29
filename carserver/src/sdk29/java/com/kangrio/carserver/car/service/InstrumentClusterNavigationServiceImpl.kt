package com.kangrio.carserver.car.service

import android.car.cluster.renderer.IInstrumentClusterNavigation
import android.car.navigation.CarNavigationInstrumentCluster
import android.os.Bundle

class InstrumentClusterNavigationServiceImpl(val instrumentClusterNavigationService: InstrumentClusterNavigationService) : IInstrumentClusterNavigation.Stub() {
    override fun getInstrumentClusterInfo(): CarNavigationInstrumentCluster {
        return instrumentClusterNavigationService.getInstrumentClusterInfo()
    }

    override fun onNavigationStateChanged(bundle: Bundle?) {
        instrumentClusterNavigationService.onNavigationStateChanged(bundle)
    }
}
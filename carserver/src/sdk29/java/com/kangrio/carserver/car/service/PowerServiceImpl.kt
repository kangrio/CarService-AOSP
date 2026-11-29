package com.kangrio.carserver.car.service

import android.car.hardware.power.ICarPower
import android.car.hardware.power.ICarPowerStateListener
import com.kangrio.carserver.util.LogUtils
import com.kangrio.carserver.util.TAG


class PowerServiceImpl : ICarPower.Stub() {
    override fun finished(p0: ICarPowerStateListener?) {
        LogUtils.i(TAG, "finished p0=$p0")
    }

    override fun getPowerState(): Int {
        LogUtils.i(TAG, "getPowerState")
        return ON
    }

    override fun registerListener(p0: ICarPowerStateListener?) {
        LogUtils.i(TAG, "registerListener p0=$p0")
    }

    override fun registerListenerWithCompletion(p0: ICarPowerStateListener?) {
        LogUtils.i(TAG, "registerListenerWithCompletion p0=$p0")
    }

    override fun requestShutdownOnNextSuspend() {
        LogUtils.i(TAG, "requestShutdownOnNextSuspend")
    }

    override fun scheduleNextWakeupTime(p0: Int) {
        LogUtils.i(TAG, "scheduleNextWakeupTime p0=$p0")
    }

    override fun unregisterListener(p0: ICarPowerStateListener?) {
        LogUtils.i(TAG, "unregisterListener p0=$p0")
    }

    companion object {
        const val INVALID: Int = 0
        const val ON: Int = 6
        const val SHUTDOWN_CANCELLED: Int = 8
        const val SHUTDOWN_ENTER: Int = 5
        const val SHUTDOWN_PREPARE: Int = 7
        const val SUSPEND_ENTER: Int = 2
        const val SUSPEND_EXIT: Int = 3
        const val WAIT_FOR_VHAL: Int = 1
    }
}
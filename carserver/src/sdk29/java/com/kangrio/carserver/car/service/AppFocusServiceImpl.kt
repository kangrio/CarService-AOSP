package com.kangrio.carserver.car.service

import android.car.CarAppFocusManager.APP_FOCUS_REQUEST_FAILED
import android.car.CarAppFocusManager.APP_FOCUS_REQUEST_SUCCEEDED
import android.car.IAppFocus
import android.car.IAppFocusListener
import android.car.IAppFocusOwnershipCallback
import android.os.RemoteCallbackList
import com.kangrio.carserver.util.LogUtils

class AppFocusServiceImpl(val appFocusService: AppFocusService) : IAppFocus.Stub() {
    override fun registerFocusListener(callback: IAppFocusListener?, appType: Int) {
        appFocusService.registerFocusListener(callback, appType)
    }

    override fun unregisterFocusListener(callback: IAppFocusListener?, appType: Int) {
        appFocusService.unregisterFocusListener(callback, appType)
    }

    override fun getActiveAppTypes(): IntArray {
        return appFocusService.getActiveAppTypes()
    }

    override fun isOwningFocus(callback: IAppFocusOwnershipCallback?, appType: Int): Boolean {
        return appFocusService.isOwningFocus(callback, appType)
    }

    override fun requestAppFocus(callback: IAppFocusOwnershipCallback?, appType: Int): Int {
        return appFocusService.requestAppFocus(callback, appType)
    }

    override fun abandonAppFocus(callback: IAppFocusOwnershipCallback?, appType: Int) {
        appFocusService.abandonAppFocus(callback, appType)
    }
}
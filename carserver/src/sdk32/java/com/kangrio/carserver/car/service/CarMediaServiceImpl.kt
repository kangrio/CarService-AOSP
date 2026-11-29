package com.kangrio.carserver.car.service

import android.car.media.ICarMedia
import android.car.media.ICarMediaSourceListener
import android.content.ComponentName
import android.os.IBinder
import android.os.RemoteException
import com.kangrio.carserver.util.LogUtils
import com.kangrio.carserver.util.TAG
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

class CarMediaServiceImpl(val carMediaService: CarMediaService) : ICarMedia.Stub() {
    override fun getLastMediaSources(p0: Int): List<ComponentName?> {
        return carMediaService.getLastMediaSources(p0)
    }

    override fun getMediaSource(id: Int): ComponentName? {
        return carMediaService.getMediaSource(id)
    }

    override fun isIndependentPlaybackConfig(): Boolean {
        return carMediaService.isIndependentPlaybackConfig()
    }

    override fun registerMediaSourceListener(
        listener: ICarMediaSourceListener,
        id: Int
    ) {
        carMediaService.registerMediaSourceListener(listener, id)
    }

    override fun setIndependentPlaybackConfig(p0: Boolean) {
        carMediaService.setIndependentPlaybackConfig(p0)
    }

    override fun unregisterMediaSourceListener(
        listener: ICarMediaSourceListener,
        id: Int
    ) {
        carMediaService.unregisterMediaSourceListener(listener, id)
    }

    override fun setMediaSource(component: ComponentName, id: Int) {
        carMediaService.setMediaSource(component, id)
    }
}
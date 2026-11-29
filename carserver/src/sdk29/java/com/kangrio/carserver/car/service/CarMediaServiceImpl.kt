package com.kangrio.carserver.car.service

import android.car.media.ICarMedia
import android.car.media.ICarMediaSourceListener
import android.content.ComponentName

class CarMediaServiceImpl(val carMediaService: CarMediaService) : ICarMedia.Stub() {

    override fun getMediaSource(): ComponentName? {
        return carMediaService.getMediaSource(0)
    }

    override fun registerMediaSourceListener(
        listener: ICarMediaSourceListener
    ) {
        carMediaService.registerMediaSourceListener(listener, 0)
    }

    override fun unregisterMediaSourceListener(
        listener: ICarMediaSourceListener
    ) {
        carMediaService.unregisterMediaSourceListener(listener, 0)
    }

    override fun setMediaSource(component: ComponentName) {
        carMediaService.setMediaSource(component, 0)
    }
}
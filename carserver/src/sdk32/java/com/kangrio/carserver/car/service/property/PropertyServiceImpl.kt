package com.kangrio.carserver.car.service.property

import android.car.hardware.CarPropertyConfig
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.ICarProperty
import android.car.hardware.property.ICarPropertyEventListener

class PropertyServiceImpl(val propertyService: PropertyService) : ICarProperty.Stub() {
    override fun getProperty(propId: Int, zone: Int): CarPropertyValue<*>? {
        return propertyService.getProperty(propId, zone)
    }

    override fun getPropertyConfigList(propIds: IntArray?): List<CarPropertyConfig<*>?> {
        return propertyService.getPropertyList().filter { propIds?.contains(it.propertyId) == true }
    }

    override fun getPropertyList(): List<CarPropertyConfig<*>?> {
        return propertyService.getPropertyList()
    }

    override fun getReadPermission(propId: Int): String? {
        return propertyService.getReadPermission(propId)
    }

    override fun getWritePermission(propId: Int): String? {
        return propertyService.getWritePermission(propId)
    }

    override fun registerListener(propId: Int, rate: Float, callback: ICarPropertyEventListener?) {
        propertyService.registerListener(propId, rate, callback)
    }

    override fun setProperty(prop: CarPropertyValue<*>?, p1: ICarPropertyEventListener?) {
        propertyService.setProperty(prop)
    }

    override fun unregisterListener(propId: Int, callback: ICarPropertyEventListener?) {
        propertyService.unregisterListener(propId, callback)
    }
}
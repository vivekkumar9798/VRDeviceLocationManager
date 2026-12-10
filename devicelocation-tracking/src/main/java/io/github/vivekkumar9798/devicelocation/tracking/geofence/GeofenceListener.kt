package io.github.vivekkumar9798.devicelocation.tracking.geofence

fun interface GeofenceListener {
    fun onGeofenceEvent(event: GeofenceEvent)
}

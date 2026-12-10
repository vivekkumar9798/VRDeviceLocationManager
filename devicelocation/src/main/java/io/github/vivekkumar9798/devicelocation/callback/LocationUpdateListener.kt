package io.github.vivekkumar9798.devicelocation.callback

import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.model.TrackingMode
import io.github.vivekkumar9798.devicelocation.model.VRLocation

fun interface LocationUpdateListener {

    fun onLocationUpdate(location: VRLocation)

    fun onLocationUpdateError(error: LocationError) {}

    fun onTrackingModeChanged(mode: TrackingMode) {}
}

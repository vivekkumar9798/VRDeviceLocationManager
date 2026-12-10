package io.github.vivekkumar9798.devicelocation.callback

import android.location.Location
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.model.VRLocation

interface LocationCallBacks {

    fun onCurrentLocationFound(location: Location, pincode: String)

    fun onGpsNotAllowedByUser()

    fun onLocationPermissionDenied()

    fun onLocationResult(result: VRLocation) {}

    fun onLocationError(error: LocationError) {}
}

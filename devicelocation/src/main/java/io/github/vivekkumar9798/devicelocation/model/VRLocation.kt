package io.github.vivekkumar9798.devicelocation.model

import android.location.Location
import io.github.vivekkumar9798.devicelocation.distance.DistanceUtils

data class VRLocation(
    val location: Location,
    val address: VRAddress?,
    val isMock: Boolean,
    val isPrecise: Boolean = true,
    val isFromCache: Boolean = false,
) {
    val latitude: Double get() = location.latitude
    val longitude: Double get() = location.longitude
    val accuracyMeters: Float get() = location.accuracy
    val timeMillis: Long get() = location.time
    val pincode: String get() = address?.pincode.orEmpty()

    val speedKmph: Float?
        get() = if (location.hasSpeed()) location.speed * MPS_TO_KMPH else null

    val bearingDegrees: Float?
        get() = if (location.hasBearing()) location.bearing else null

    val direction: CompassDirection?
        get() = bearingDegrees?.let { CompassDirection.fromBearing(it.toDouble()) }

    val altitudeMeters: Double?
        get() = if (location.hasAltitude()) location.altitude else null

    fun distanceTo(other: VRLocation): Double = distanceTo(other.latitude, other.longitude)

    fun distanceTo(latitude: Double, longitude: Double): Double =
        DistanceUtils.distanceMeters(this.latitude, this.longitude, latitude, longitude)

    fun bearingTo(other: VRLocation): Double =
        DistanceUtils.bearingDegrees(latitude, longitude, other.latitude, other.longitude)

    private companion object {
        const val MPS_TO_KMPH = 3.6f
    }
}

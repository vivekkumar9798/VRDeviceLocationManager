package io.github.vivekkumar9798.devicelocation.tracking.model

import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.model.TrackingMode
import io.github.vivekkumar9798.devicelocation.model.VRLocation

data class TrackingState(
    val isRunning: Boolean = false,
    val tripId: String? = null,
    val startedAtMillis: Long? = null,
    val pointCount: Int = 0,
    val distanceMeters: Double = 0.0,
    val lastLocation: VRLocation? = null,
    val mode: TrackingMode = TrackingMode.NORMAL,
    val error: LocationError? = null,
)

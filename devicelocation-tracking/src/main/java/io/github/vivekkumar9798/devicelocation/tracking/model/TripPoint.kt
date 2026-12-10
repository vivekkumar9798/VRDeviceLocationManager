package io.github.vivekkumar9798.devicelocation.tracking.model

import io.github.vivekkumar9798.devicelocation.model.VRLocation

data class TripPoint(
    val latitude: Double,
    val longitude: Double,
    val timeMillis: Long,
    val accuracyMeters: Float?,
    val speedMps: Float?,
    val altitudeMeters: Double?,
) {
    companion object {
        @JvmStatic
        fun from(location: VRLocation): TripPoint {
            val raw = location.location
            return TripPoint(
                latitude = raw.latitude,
                longitude = raw.longitude,
                timeMillis = raw.time,
                accuracyMeters = if (raw.hasAccuracy()) raw.accuracy else null,
                speedMps = if (raw.hasSpeed()) raw.speed else null,
                altitudeMeters = if (raw.hasAltitude()) raw.altitude else null,
            )
        }
    }
}

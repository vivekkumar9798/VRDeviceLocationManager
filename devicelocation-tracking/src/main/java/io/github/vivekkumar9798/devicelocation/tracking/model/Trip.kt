package io.github.vivekkumar9798.devicelocation.tracking.model

import io.github.vivekkumar9798.devicelocation.distance.DistanceUtils

data class Trip(
    val id: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val points: List<TripPoint>,
) {
    val isActive: Boolean get() = endedAtMillis == null

    val distanceMeters: Double by lazy {
        points.zipWithNext { a, b ->
            DistanceUtils.distanceMeters(a.latitude, a.longitude, b.latitude, b.longitude)
        }.sum()
    }

    val durationMillis: Long
        get() = ((endedAtMillis ?: points.lastOrNull()?.timeMillis ?: startedAtMillis) - startedAtMillis)
            .coerceAtLeast(0L)

    val averageSpeedKmph: Double
        get() {
            val hours = durationMillis / MILLIS_IN_HOUR
            return if (hours > 0) (distanceMeters / METERS_IN_KM) / hours else 0.0
        }

    val maxSpeedKmph: Double
        get() = points.mapNotNull { it.speedMps }.maxOrNull()?.times(MPS_TO_KMPH) ?: 0.0

    private companion object {
        const val MILLIS_IN_HOUR = 3_600_000.0
        const val METERS_IN_KM = 1_000.0
        const val MPS_TO_KMPH = 3.6
    }
}

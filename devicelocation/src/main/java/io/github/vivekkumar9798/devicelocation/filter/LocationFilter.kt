package io.github.vivekkumar9798.devicelocation.filter

import android.location.Location
import androidx.core.location.LocationCompat
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.distance.DistanceUtils

internal class LocationFilter(private val config: LocationConfig) {

    private val kalman = KalmanLatLng(PROCESS_NOISE_MPS)
    private var lastAccepted: Location? = null
    private var rejectedInRow = 0

    fun process(location: Location): Location? {
        if (!config.filterJumps) return location
        val forceAccept = rejectedInRow >= MAX_REJECTS_IN_ROW
        if (!forceAccept && (isInaccurate(location) || isJump(location))) {
            rejectedInRow++
            return null
        }
        if (forceAccept) kalman.reset()
        rejectedInRow = 0
        lastAccepted = location
        return if (config.smoothLocations) smooth(location) else location
    }

    private fun isInaccurate(location: Location): Boolean =
        location.hasAccuracy() && location.accuracy > config.maxAcceptedAccuracyMeters

    private fun isJump(location: Location): Boolean {
        val previous = lastAccepted ?: return false
        val seconds = (elapsedMillis(location) - elapsedMillis(previous)) / MILLIS_IN_SECOND
        if (seconds <= 0) return false
        val meters = DistanceUtils.distanceMeters(
            previous.latitude,
            previous.longitude,
            location.latitude,
            location.longitude,
        )
        val speedKmph = meters / seconds * MPS_TO_KMPH
        return speedKmph > config.maxSpeedKmph
    }

    private fun smooth(location: Location): Location {
        val (lat, lng) = kalman.process(
            location.latitude,
            location.longitude,
            location.accuracy.toDouble(),
            elapsedMillis(location),
        )
        return Location(location).apply {
            latitude = lat
            longitude = lng
        }
    }

    private fun elapsedMillis(location: Location): Long {
        val elapsed = LocationCompat.getElapsedRealtimeMillis(location)
        return if (elapsed > 0) elapsed else location.time
    }

    private companion object {
        const val PROCESS_NOISE_MPS = 3.0
        const val MAX_REJECTS_IN_ROW = 3
        const val MILLIS_IN_SECOND = 1_000.0
        const val MPS_TO_KMPH = 3.6
    }
}

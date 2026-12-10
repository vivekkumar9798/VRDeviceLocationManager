package io.github.vivekkumar9798.devicelocation.filter

import kotlin.math.max

internal class KalmanLatLng(private val processNoiseMetersPerSecond: Double) {

    private var latitude = 0.0
    private var longitude = 0.0
    private var variance = -1.0
    private var timestampMillis = 0L

    val isInitialized: Boolean get() = variance >= 0

    fun reset() {
        variance = -1.0
    }

    fun process(lat: Double, lng: Double, accuracyMeters: Double, timeMillis: Long): Pair<Double, Double> {
        val accuracy = max(accuracyMeters, MIN_ACCURACY_METERS)
        if (!isInitialized) {
            latitude = lat
            longitude = lng
            variance = accuracy * accuracy
            timestampMillis = timeMillis
            return latitude to longitude
        }
        val elapsed = timeMillis - timestampMillis
        if (elapsed > 0) {
            variance += elapsed * processNoiseMetersPerSecond * processNoiseMetersPerSecond / MILLIS_IN_SECOND
            timestampMillis = timeMillis
        }
        val gain = variance / (variance + accuracy * accuracy)
        latitude += gain * (lat - latitude)
        longitude += gain * (lng - longitude)
        variance *= (1 - gain)
        return latitude to longitude
    }

    private companion object {
        const val MIN_ACCURACY_METERS = 1.0
        const val MILLIS_IN_SECOND = 1_000.0
    }
}

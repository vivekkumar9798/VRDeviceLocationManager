package io.github.vivekkumar9798.devicelocation.power

import android.content.Context
import android.location.Location
import android.os.BatteryManager
import android.os.SystemClock
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.distance.DistanceUtils
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.TrackingMode

internal class AdaptiveTrackingController(context: Context, private val enabled: Boolean) {

    private val batteryManager = context.getSystemService(BatteryManager::class.java)
    private var anchor: Location? = null
    private var anchorTime = 0L

    var mode: TrackingMode = TrackingMode.NORMAL
        private set

    fun evaluate(location: Location): TrackingMode {
        if (!enabled) return TrackingMode.NORMAL
        val now = SystemClock.elapsedRealtime()
        val previous = anchor
        val moving = (location.hasSpeed() && location.speed >= MOVING_SPEED_MPS) ||
            (previous != null && distance(previous, location) >= MOVING_DISTANCE_METERS)
        if (previous == null || moving) {
            anchor = location
            anchorTime = now
        }
        mode = when {
            isBatteryLow() -> TrackingMode.LOW_BATTERY
            !moving && previous != null && now - anchorTime >= STATIONARY_AFTER_MILLIS -> TrackingMode.STATIONARY
            else -> TrackingMode.NORMAL
        }
        return mode
    }

    private fun isBatteryLow(): Boolean {
        val manager = batteryManager ?: return false
        val level = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return level in 0..LOW_BATTERY_PERCENT && !manager.isCharging
    }

    private fun distance(from: Location, to: Location): Double =
        DistanceUtils.distanceMeters(from.latitude, from.longitude, to.latitude, to.longitude)

    companion object {
        private const val MOVING_SPEED_MPS = 1.0f
        private const val MOVING_DISTANCE_METERS = 25.0
        private const val STATIONARY_AFTER_MILLIS = 60_000L
        private const val LOW_BATTERY_PERCENT = 20
        private const val STATIONARY_FACTOR = 4
        private const val LOW_BATTERY_FACTOR = 2

        fun configFor(config: LocationConfig, mode: TrackingMode): LocationConfig = when (mode) {
            TrackingMode.NORMAL -> config
            TrackingMode.STATIONARY -> config.copy(
                updateIntervalMillis = config.updateIntervalMillis * STATIONARY_FACTOR,
                minUpdateIntervalMillis = config.minUpdateIntervalMillis * STATIONARY_FACTOR,
            )
            TrackingMode.LOW_BATTERY -> config.copy(
                updateIntervalMillis = config.updateIntervalMillis * LOW_BATTERY_FACTOR,
                minUpdateIntervalMillis = config.minUpdateIntervalMillis * LOW_BATTERY_FACTOR,
            )
        }

        fun accuracyFor(accuracy: LocationAccuracy, mode: TrackingMode): LocationAccuracy =
            if (mode != TrackingMode.NORMAL && accuracy == LocationAccuracy.HIGH) LocationAccuracy.BALANCED else accuracy
    }
}

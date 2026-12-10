package io.github.vivekkumar9798.devicelocation.distance

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

object DistanceUtils {

    private const val EARTH_RADIUS_METERS = 6_371_008.8
    private const val METERS_IN_KM = 1_000.0
    private const val MILLIS_IN_MINUTE = 60_000L
    private const val MINUTES_IN_HOUR = 60L

    @JvmStatic
    fun distanceMeters(fromLat: Double, fromLng: Double, toLat: Double, toLng: Double): Double {
        val dLat = Math.toRadians(toLat - fromLat)
        val dLng = Math.toRadians(toLng - fromLng)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(fromLat)) * cos(Math.toRadians(toLat)) * sin(dLng / 2) * sin(dLng / 2)
        return EARTH_RADIUS_METERS * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    @JvmStatic
    fun bearingDegrees(fromLat: Double, fromLng: Double, toLat: Double, toLng: Double): Double {
        val lat1 = Math.toRadians(fromLat)
        val lat2 = Math.toRadians(toLat)
        val dLng = Math.toRadians(toLng - fromLng)
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    @JvmStatic
    fun isWithinRadius(
        lat: Double,
        lng: Double,
        centerLat: Double,
        centerLng: Double,
        radiusMeters: Double,
    ): Boolean = distanceMeters(lat, lng, centerLat, centerLng) <= radiusMeters

    @JvmStatic
    fun formatDistance(meters: Double, locale: Locale = Locale.getDefault()): String = when {
        meters < METERS_IN_KM -> String.format(locale, "%d m", meters.roundToLong())
        else -> String.format(locale, "%.1f km", meters / METERS_IN_KM)
    }

    @JvmStatic
    fun estimateTravelTimeMillis(distanceMeters: Double, speedKmph: Double): Long? {
        if (speedKmph <= 0.0 || distanceMeters < 0.0) return null
        val hours = (distanceMeters / METERS_IN_KM) / speedKmph
        return (hours * MINUTES_IN_HOUR * MILLIS_IN_MINUTE).roundToLong()
    }

    @JvmStatic
    fun formatDuration(millis: Long): String {
        val totalMinutes = (millis + MILLIS_IN_MINUTE / 2) / MILLIS_IN_MINUTE
        val hours = totalMinutes / MINUTES_IN_HOUR
        val minutes = totalMinutes % MINUTES_IN_HOUR
        return when {
            totalMinutes < 1 -> "< 1 min"
            hours == 0L -> "$minutes min"
            minutes == 0L -> "$hours h"
            else -> "$hours h $minutes min"
        }
    }
}

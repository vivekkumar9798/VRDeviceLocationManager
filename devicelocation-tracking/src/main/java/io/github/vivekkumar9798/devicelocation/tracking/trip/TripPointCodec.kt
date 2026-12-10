package io.github.vivekkumar9798.devicelocation.tracking.trip

import io.github.vivekkumar9798.devicelocation.tracking.model.TripPoint
import java.util.Locale

internal object TripPointCodec {

    private const val SEPARATOR = ","
    private const val FIELD_COUNT = 6

    fun encode(point: TripPoint): String = listOf(
        String.format(Locale.US, "%.7f", point.latitude),
        String.format(Locale.US, "%.7f", point.longitude),
        point.timeMillis.toString(),
        point.accuracyMeters?.let { String.format(Locale.US, "%.1f", it) }.orEmpty(),
        point.speedMps?.let { String.format(Locale.US, "%.2f", it) }.orEmpty(),
        point.altitudeMeters?.let { String.format(Locale.US, "%.1f", it) }.orEmpty(),
    ).joinToString(SEPARATOR)

    fun decode(line: String): TripPoint? {
        val parts = line.split(SEPARATOR)
        if (parts.size != FIELD_COUNT) return null
        return try {
            TripPoint(
                latitude = parts[0].toDouble(),
                longitude = parts[1].toDouble(),
                timeMillis = parts[2].toLong(),
                accuracyMeters = parts[3].toFloatOrNull(),
                speedMps = parts[4].toFloatOrNull(),
                altitudeMeters = parts[5].toDoubleOrNull(),
            )
        } catch (e: NumberFormatException) {
            null
        }
    }
}

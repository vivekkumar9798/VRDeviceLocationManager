package io.github.vivekkumar9798.devicelocation.tracking.trip

import io.github.vivekkumar9798.devicelocation.tracking.model.Trip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object GpxWriter {

    @JvmStatic
    fun write(trip: Trip, name: String = "Trip ${trip.id}"): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
            append("<gpx version=\"1.1\" creator=\"VRDeviceLocationManager\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
            append("  <trk>\n")
            append("    <name>").append(escape(name)).append("</name>\n")
            append("    <trkseg>\n")
            trip.points.forEach { point ->
                append("      <trkpt lat=\"")
                append(String.format(Locale.US, "%.7f", point.latitude))
                append("\" lon=\"")
                append(String.format(Locale.US, "%.7f", point.longitude))
                append("\">")
                point.altitudeMeters?.let { append("<ele>").append(String.format(Locale.US, "%.1f", it)).append("</ele>") }
                append("<time>").append(format.format(Date(point.timeMillis))).append("</time>")
                append("</trkpt>\n")
            }
            append("    </trkseg>\n")
            append("  </trk>\n")
            append("</gpx>\n")
        }
    }

    private fun escape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}

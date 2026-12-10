package io.github.vivekkumar9798.devicelocation.tracking

import io.github.vivekkumar9798.devicelocation.tracking.model.Trip
import io.github.vivekkumar9798.devicelocation.tracking.model.TripPoint
import io.github.vivekkumar9798.devicelocation.tracking.trip.GpxWriter
import io.github.vivekkumar9798.devicelocation.tracking.trip.TripPointCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripTest {

    private val start = TripPoint(28.6139, 77.2090, 0L, 5f, 10f, 200.0)
    private val end = TripPoint(28.6239, 77.2090, 3_600_000L, null, 20f, null)
    private val trip = Trip("abc", 0L, 3_600_000L, listOf(start, end))

    @Test
    fun distanceAndSpeedAreComputed() {
        assertEquals(1_112.0, trip.distanceMeters, 5.0)
        assertEquals(1.112, trip.averageSpeedKmph, 0.01)
        assertEquals(72.0, trip.maxSpeedKmph, 0.01)
    }

    @Test
    fun codecRoundTripsPoints() {
        val decoded = TripPointCodec.decode(TripPointCodec.encode(end))
        assertNotNull(decoded)
        assertEquals(end.latitude, decoded!!.latitude, 1e-6)
        assertNull(decoded.accuracyMeters)
        assertNull(TripPointCodec.decode("bad,line"))
    }

    @Test
    fun gpxContainsAllPoints() {
        val gpx = GpxWriter.write(trip, "Office & home")
        assertEquals(2, Regex("<trkpt").findAll(gpx).count())
        assertTrue(gpx.contains("Office &amp; home"))
        assertTrue(gpx.contains("<time>1970-01-01T01:00:00Z</time>"))
    }
}

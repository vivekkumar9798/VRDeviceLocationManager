package io.github.vivekkumar9798.devicelocation

import io.github.vivekkumar9798.devicelocation.distance.DistanceUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class DistanceUtilsTest {

    @Test
    fun distanceBetweenDelhiAndNoidaIsAbout20Km() {
        val meters = DistanceUtils.distanceMeters(28.6139, 77.2090, 28.5355, 77.3910)
        assertEquals(19_700.0, meters, 300.0)
    }

    @Test
    fun distanceToSamePointIsZero() {
        assertEquals(0.0, DistanceUtils.distanceMeters(28.6, 77.3, 28.6, 77.3), 0.0001)
    }

    @Test
    fun bearingPointsEastAndNorth() {
        assertEquals(90.0, DistanceUtils.bearingDegrees(0.0, 0.0, 0.0, 1.0), 0.01)
        assertEquals(0.0, DistanceUtils.bearingDegrees(0.0, 0.0, 1.0, 0.0), 0.01)
    }

    @Test
    fun withinRadius() {
        assertTrue(DistanceUtils.isWithinRadius(28.6163, 77.3772, 28.6164, 77.3773, 50.0))
        assertFalse(DistanceUtils.isWithinRadius(28.6163, 77.3772, 28.6263, 77.3772, 50.0))
    }

    @Test
    fun formatsMetersAndKilometers() {
        assertEquals("850 m", DistanceUtils.formatDistance(849.6, Locale.US))
        assertEquals("2.4 km", DistanceUtils.formatDistance(2_400.0, Locale.US))
    }

    @Test
    fun estimatesTravelTime() {
        assertEquals(30 * 60_000L, DistanceUtils.estimateTravelTimeMillis(20_000.0, 40.0))
        assertNull(DistanceUtils.estimateTravelTimeMillis(1_000.0, 0.0))
    }

    @Test
    fun formatsDuration() {
        assertEquals("< 1 min", DistanceUtils.formatDuration(10_000L))
        assertEquals("12 min", DistanceUtils.formatDuration(12 * 60_000L))
        assertEquals("1 h", DistanceUtils.formatDuration(60 * 60_000L))
        assertEquals("1 h 5 min", DistanceUtils.formatDuration(65 * 60_000L))
    }
}

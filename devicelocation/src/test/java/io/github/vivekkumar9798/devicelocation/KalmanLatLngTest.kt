package io.github.vivekkumar9798.devicelocation

import io.github.vivekkumar9798.devicelocation.filter.KalmanLatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class KalmanLatLngTest {

    @Test
    fun firstPointIsReturnedAsIs() {
        val filter = KalmanLatLng(3.0)
        val (lat, lng) = filter.process(28.6, 77.3, 10.0, 1_000L)
        assertEquals(28.6, lat, 0.0)
        assertEquals(77.3, lng, 0.0)
    }

    @Test
    fun inaccurateJumpIsDampened() {
        val filter = KalmanLatLng(3.0)
        filter.process(28.6000, 77.3000, 5.0, 0L)
        val (lat, _) = filter.process(28.6100, 77.3000, 200.0, 1_000L)
        assertTrue(abs(lat - 28.6000) < abs(28.6100 - 28.6000) * 0.1)
    }

    @Test
    fun resetStartsFresh() {
        val filter = KalmanLatLng(3.0)
        filter.process(28.6, 77.3, 5.0, 0L)
        filter.reset()
        val (lat, _) = filter.process(30.0, 78.0, 5.0, 1_000L)
        assertEquals(30.0, lat, 0.0)
    }
}

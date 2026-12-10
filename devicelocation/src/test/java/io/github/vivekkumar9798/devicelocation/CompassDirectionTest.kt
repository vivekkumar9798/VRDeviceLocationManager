package io.github.vivekkumar9798.devicelocation

import io.github.vivekkumar9798.devicelocation.model.CompassDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class CompassDirectionTest {

    @Test
    fun mapsBearingToDirection() {
        assertEquals(CompassDirection.NORTH, CompassDirection.fromBearing(0.0))
        assertEquals(CompassDirection.NORTH, CompassDirection.fromBearing(359.0))
        assertEquals(CompassDirection.NORTH_EAST, CompassDirection.fromBearing(45.0))
        assertEquals(CompassDirection.EAST, CompassDirection.fromBearing(90.0))
        assertEquals(CompassDirection.SOUTH, CompassDirection.fromBearing(180.0))
        assertEquals(CompassDirection.WEST, CompassDirection.fromBearing(-90.0))
        assertEquals(CompassDirection.NORTH_WEST, CompassDirection.fromBearing(315.0))
    }
}

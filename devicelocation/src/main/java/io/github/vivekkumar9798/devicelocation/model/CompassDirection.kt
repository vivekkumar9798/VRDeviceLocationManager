package io.github.vivekkumar9798.devicelocation.model

enum class CompassDirection(val shortName: String) {
    NORTH("N"),
    NORTH_EAST("NE"),
    EAST("E"),
    SOUTH_EAST("SE"),
    SOUTH("S"),
    SOUTH_WEST("SW"),
    WEST("W"),
    NORTH_WEST("NW");

    companion object {
        @JvmStatic
        fun fromBearing(bearingDegrees: Double): CompassDirection {
            val normalized = ((bearingDegrees % 360.0) + 360.0) % 360.0
            val index = ((normalized + 22.5) / 45.0).toInt() % entries.size
            return entries[index]
        }
    }
}

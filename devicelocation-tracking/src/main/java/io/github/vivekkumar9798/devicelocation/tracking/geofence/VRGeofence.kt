package io.github.vivekkumar9798.devicelocation.tracking.geofence

data class VRGeofence(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float,
    val notifyOnEnter: Boolean = true,
    val notifyOnExit: Boolean = true,
    val notifyOnDwell: Boolean = false,
    val dwellDelayMillis: Int = 60_000,
    val expirationMillis: Long = NEVER_EXPIRE,
) {
    companion object {
        const val NEVER_EXPIRE = -1L
    }
}

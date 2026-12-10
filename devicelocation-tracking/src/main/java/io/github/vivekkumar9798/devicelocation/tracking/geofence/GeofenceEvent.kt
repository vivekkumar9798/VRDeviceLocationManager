package io.github.vivekkumar9798.devicelocation.tracking.geofence

data class GeofenceEvent(
    val geofenceIds: List<String>,
    val transition: GeofenceTransition,
    val latitude: Double?,
    val longitude: Double?,
    val timeMillis: Long,
)

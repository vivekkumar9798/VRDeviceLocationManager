package io.github.vivekkumar9798.devicelocation.model

import android.location.Location

sealed class LocationError(message: String, cause: Throwable? = null) : Exception(message, cause) {

    class PermissionDenied : LocationError("Location permission was denied")

    class PermissionPermanentlyDenied :
        LocationError("Location permission was permanently denied, open app settings to allow it")

    class PreciseLocationDenied :
        LocationError("Only approximate location was allowed, precise location is required")

    class GpsNotEnabled : LocationError("User did not turn on location services")

    class SettingsUnavailable(cause: Throwable) :
        LocationError("Location settings cannot be changed on this device", cause)

    class PlayServicesUnavailable(val statusCode: Int) :
        LocationError("Google Play services is not available (status $statusCode)")

    class Timeout(val timeoutMillis: Long) :
        LocationError("Location was not found within $timeoutMillis ms")

    class LocationUnavailable : LocationError("Location is not available right now")

    class MockLocationDetected(val location: Location) :
        LocationError("A mock (fake GPS) location was detected")

    class Unknown(cause: Throwable) : LocationError(cause.message ?: "Unknown location error", cause)
}

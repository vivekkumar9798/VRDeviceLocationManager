package io.github.vivekkumar9798.devicelocation.provider

import android.Manifest
import android.content.Context
import android.location.Location
import android.os.Looper
import androidx.annotation.RequiresPermission
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.utils.Cancellable

internal class LocationUpdatesProvider(context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    fun start(
        config: LocationConfig,
        accuracy: LocationAccuracy,
        onUpdate: (Location) -> Unit,
        onError: (LocationError) -> Unit,
    ): Cancellable {
        val request = LocationRequest.Builder(accuracy.priority, config.updateIntervalMillis)
            .setMinUpdateIntervalMillis(config.minUpdateIntervalMillis)
            .setMinUpdateDistanceMeters(config.minUpdateDistanceMeters)
            .build()

        var stopped = false
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (!stopped) result.lastLocation?.let(onUpdate)
            }
        }
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            .addOnFailureListener { error ->
                if (!stopped) onError(LocationError.Unknown(error))
            }
        return Cancellable {
            stopped = true
            fusedClient.removeLocationUpdates(callback)
        }
    }
}

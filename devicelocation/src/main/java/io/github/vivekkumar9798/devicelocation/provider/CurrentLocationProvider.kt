package io.github.vivekkumar9798.devicelocation.provider

import android.Manifest
import android.content.Context
import android.location.Location
import android.os.SystemClock
import androidx.annotation.RequiresPermission
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.tasks.CancellationTokenSource
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.utils.Cancellable

internal class CurrentLocationProvider(context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    fun fetch(
        config: LocationConfig,
        accuracy: LocationAccuracy,
        onFound: (Location) -> Unit,
        onError: (LocationError) -> Unit,
    ): Cancellable {
        val source = CancellationTokenSource()
        val startedAt = SystemClock.elapsedRealtime()
        val request = CurrentLocationRequest.Builder()
            .setPriority(accuracy.priority)
            .setMaxUpdateAgeMillis(config.maxLocationAgeMillis)
            .setDurationMillis(config.timeoutMillis)
            .build()

        fusedClient.getCurrentLocation(request, source.token)
            .addOnSuccessListener { location ->
                when {
                    source.token.isCancellationRequested -> Unit
                    location != null -> onFound(location)
                    else -> fetchLast(source, config, startedAt, onFound, onError)
                }
            }
            .addOnFailureListener { error ->
                if (!source.token.isCancellationRequested) onError(LocationError.Unknown(error))
            }
        return Cancellable { source.cancel() }
    }

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun fetchLast(
        source: CancellationTokenSource,
        config: LocationConfig,
        startedAt: Long,
        onFound: (Location) -> Unit,
        onError: (LocationError) -> Unit,
    ) {
        fusedClient.lastLocation
            .addOnSuccessListener { location ->
                when {
                    source.token.isCancellationRequested -> Unit
                    location != null -> onFound(location)
                    SystemClock.elapsedRealtime() - startedAt >= config.timeoutMillis ->
                        onError(LocationError.Timeout(config.timeoutMillis))
                    else -> onError(LocationError.LocationUnavailable())
                }
            }
            .addOnFailureListener { error ->
                if (!source.token.isCancellationRequested) onError(LocationError.Unknown(error))
            }
    }
}

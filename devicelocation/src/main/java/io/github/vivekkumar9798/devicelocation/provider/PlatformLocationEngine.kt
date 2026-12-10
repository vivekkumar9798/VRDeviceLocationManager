package io.github.vivekkumar9798.devicelocation.provider

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.location.LocationCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.utils.Cancellable

internal class PlatformLocationEngine(context: Context) : LocationEngine {

    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val mainExecutor = ContextCompat.getMainExecutor(context)
    private val handler = Handler(Looper.getMainLooper())

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun fetch(
        config: LocationConfig,
        accuracy: LocationAccuracy,
        onFound: (Location) -> Unit,
        onError: (LocationError) -> Unit,
    ): Cancellable {
        val recent = bestLastKnown()?.takeIf { ageMillis(it) <= config.maxLocationAgeMillis }
        if (recent != null) {
            handler.post { onFound(recent) }
            return Cancellable.NONE
        }
        val provider = providerFor(accuracy)
        if (provider == null) {
            handler.post { onError(LocationError.GpsNotEnabled()) }
            return Cancellable.NONE
        }

        var finished = false
        val signal = CancellationSignal()
        val timeout = Runnable {
            if (finished) return@Runnable
            finished = true
            signal.cancel()
            val fallback = bestLastKnown()
            if (fallback != null) onFound(fallback) else onError(LocationError.Timeout(config.timeoutMillis))
        }
        handler.postDelayed(timeout, config.timeoutMillis)

        LocationManagerCompat.getCurrentLocation(locationManager, provider, signal, mainExecutor) { location ->
            if (finished) return@getCurrentLocation
            finished = true
            handler.removeCallbacks(timeout)
            val result = location ?: bestLastKnown()
            if (result != null) onFound(result) else onError(LocationError.LocationUnavailable())
        }

        return Cancellable {
            if (!finished) {
                finished = true
                handler.removeCallbacks(timeout)
                signal.cancel()
            }
        }
    }

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun startUpdates(
        config: LocationConfig,
        accuracy: LocationAccuracy,
        onUpdate: (Location) -> Unit,
        onError: (LocationError) -> Unit,
    ): Cancellable {
        val provider = providerFor(accuracy)
        if (provider == null) {
            handler.post { onError(LocationError.GpsNotEnabled()) }
            return Cancellable.NONE
        }
        val request = LocationRequestCompat.Builder(config.updateIntervalMillis)
            .setMinUpdateIntervalMillis(config.minUpdateIntervalMillis)
            .setMinUpdateDistanceMeters(config.minUpdateDistanceMeters)
            .setQuality(qualityFor(accuracy))
            .build()
        var stopped = false
        val listener = LocationListenerCompat { location -> if (!stopped) onUpdate(location) }
        try {
            LocationManagerCompat.requestLocationUpdates(locationManager, provider, request, listener, Looper.getMainLooper())
        } catch (e: IllegalArgumentException) {
            handler.post { onError(LocationError.Unknown(e)) }
            return Cancellable.NONE
        }
        return Cancellable {
            if (!stopped) {
                stopped = true
                LocationManagerCompat.removeUpdates(locationManager, listener)
            }
        }
    }

    private fun providerFor(accuracy: LocationAccuracy): String? {
        val enabled = locationManager.getProviders(true)
        val preferred = when (accuracy) {
            LocationAccuracy.HIGH -> listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            LocationAccuracy.BALANCED,
            LocationAccuracy.LOW_POWER -> listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            LocationAccuracy.PASSIVE -> listOf(LocationManager.PASSIVE_PROVIDER)
        }
        return preferred.firstOrNull { it in enabled }
    }

    private fun qualityFor(accuracy: LocationAccuracy): Int = when (accuracy) {
        LocationAccuracy.HIGH -> LocationRequestCompat.QUALITY_HIGH_ACCURACY
        LocationAccuracy.BALANCED -> LocationRequestCompat.QUALITY_BALANCED_POWER_ACCURACY
        LocationAccuracy.LOW_POWER,
        LocationAccuracy.PASSIVE -> LocationRequestCompat.QUALITY_LOW_POWER
    }

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun bestLastKnown(): Location? = locationManager.getProviders(true)
        .mapNotNull { locationManager.getLastKnownLocation(it) }
        .maxByOrNull { LocationCompat.getElapsedRealtimeMillis(it) }

    private fun ageMillis(location: Location): Long =
        SystemClock.elapsedRealtime() - LocationCompat.getElapsedRealtimeMillis(location)
}

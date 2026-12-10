package io.github.vivekkumar9798.devicelocation.provider

import android.Manifest
import android.content.Context
import android.location.Location
import androidx.annotation.RequiresPermission
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.utils.Cancellable

internal class FusedLocationEngine(context: Context) : LocationEngine {

    private val currentProvider = CurrentLocationProvider(context)
    private val updatesProvider = LocationUpdatesProvider(context)

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun fetch(
        config: LocationConfig,
        accuracy: LocationAccuracy,
        onFound: (Location) -> Unit,
        onError: (LocationError) -> Unit,
    ): Cancellable = currentProvider.fetch(config, accuracy, onFound, onError)

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun startUpdates(
        config: LocationConfig,
        accuracy: LocationAccuracy,
        onUpdate: (Location) -> Unit,
        onError: (LocationError) -> Unit,
    ): Cancellable = updatesProvider.start(config, accuracy, onUpdate, onError)
}

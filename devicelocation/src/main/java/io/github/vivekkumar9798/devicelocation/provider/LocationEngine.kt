package io.github.vivekkumar9798.devicelocation.provider

import android.Manifest
import android.location.Location
import androidx.annotation.RequiresPermission
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.utils.Cancellable

internal interface LocationEngine {

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    fun fetch(
        config: LocationConfig,
        accuracy: LocationAccuracy,
        onFound: (Location) -> Unit,
        onError: (LocationError) -> Unit,
    ): Cancellable

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    fun startUpdates(
        config: LocationConfig,
        accuracy: LocationAccuracy,
        onUpdate: (Location) -> Unit,
        onError: (LocationError) -> Unit,
    ): Cancellable
}

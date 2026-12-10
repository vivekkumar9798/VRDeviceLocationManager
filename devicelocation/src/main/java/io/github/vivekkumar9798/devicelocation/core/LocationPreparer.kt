package io.github.vivekkumar9798.devicelocation.core

import android.content.Intent
import android.provider.Settings
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.permission.LocationPermissionHelper
import io.github.vivekkumar9798.devicelocation.settings.LocationSettingsHelper
import io.github.vivekkumar9798.devicelocation.ui.LocationDialogs

internal class LocationPreparer(
    private val host: LocationHost,
    private val permissionHelper: LocationPermissionHelper,
    private val settingsHelper: LocationSettingsHelper,
) {

    fun prepare(
        config: LocationConfig,
        accuracy: LocationAccuracy,
        usePlayServices: Boolean,
        onReady: () -> Unit,
        onError: (LocationError) -> Unit,
    ) {
        if (!usePlayServices && !config.usePlatformFallback && !config.forcePlatformEngine) {
            settingsHelper.playServicesError()?.let {
                onError(it)
                return
            }
        }
        permissionHelper.request(config) { result ->
            when (result) {
                LocationPermissionHelper.Result.GRANTED ->
                    if (usePlayServices) {
                        settingsHelper.ensureEnabled(config, accuracy) { error ->
                            if (error == null) onReady() else onError(error)
                        }
                    } else {
                        ensurePlatformLocationEnabled(onReady, onError)
                    }
                LocationPermissionHelper.Result.DENIED -> onError(LocationError.PermissionDenied())
                LocationPermissionHelper.Result.PERMANENTLY_DENIED ->
                    onError(LocationError.PermissionPermanentlyDenied())
                LocationPermissionHelper.Result.APPROXIMATE_ONLY ->
                    onError(LocationError.PreciseLocationDenied())
            }
        }
    }

    private fun ensurePlatformLocationEnabled(onReady: () -> Unit, onError: (LocationError) -> Unit) {
        if (settingsHelper.isLocationEnabled()) {
            onReady()
            return
        }
        if (host.isActive()) {
            LocationDialogs.showEnableLocation(host.activity) {
                host.activity.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
        }
        onError(LocationError.GpsNotEnabled())
    }
}

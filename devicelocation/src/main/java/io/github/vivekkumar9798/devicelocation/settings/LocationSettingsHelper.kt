package io.github.vivekkumar9798.devicelocation.settings

import android.app.Activity
import android.content.Context
import android.location.LocationManager
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.core.LocationHost
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.LocationError

internal class LocationSettingsHelper(
    private val host: LocationHost,
    private val key: String,
) {

    private var launcher: ActivityResultLauncher<IntentSenderRequest>? = null
    private val waiters = mutableListOf<(LocationError?) -> Unit>()

    fun isGpsEnabled(): Boolean =
        locationManager()?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true

    fun isLocationEnabled(): Boolean =
        locationManager()?.let { LocationManagerCompat.isLocationEnabled(it) } == true

    fun playServicesError(): LocationError? {
        val status = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(host.activity)
        return if (status == ConnectionResult.SUCCESS) null else LocationError.PlayServicesUnavailable(status)
    }

    fun ensureEnabled(config: LocationConfig, accuracy: LocationAccuracy, onResult: (LocationError?) -> Unit) {
        waiters += onResult
        if (waiters.size > 1) return

        val request = LocationRequest.Builder(accuracy.priority, config.updateIntervalMillis)
            .setMinUpdateIntervalMillis(config.minUpdateIntervalMillis)
            .build()
        val settingsRequest = LocationSettingsRequest.Builder()
            .addLocationRequest(request)
            .setAlwaysShow(true)
            .build()

        LocationServices.getSettingsClient(host.activity)
            .checkLocationSettings(settingsRequest)
            .addOnSuccessListener { finish(null) }
            .addOnFailureListener { error ->
                when {
                    !host.isActive() -> waiters.clear()
                    error is ResolvableApiException -> askToTurnOn(error)
                    else -> finish(LocationError.SettingsUnavailable(error))
                }
            }
    }

    fun release() {
        unregister()
        waiters.clear()
    }

    private fun askToTurnOn(error: ResolvableApiException) {
        unregister()
        val newLauncher = host.activity.activityResultRegistry.register(
            key,
            ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            unregister()
            if (!host.isActive()) {
                waiters.clear()
                return@register
            }
            finish(if (result.resultCode == Activity.RESULT_OK) null else LocationError.GpsNotEnabled())
        }
        launcher = newLauncher
        try {
            newLauncher.launch(IntentSenderRequest.Builder(error.resolution).build())
        } catch (e: Exception) {
            unregister()
            finish(LocationError.Unknown(e))
        }
    }

    private fun finish(error: LocationError?) {
        val pending = waiters.toList()
        waiters.clear()
        pending.forEach { it(error) }
    }

    private fun unregister() {
        launcher?.unregister()
        launcher = null
    }

    private fun locationManager(): LocationManager? =
        host.activity.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
}

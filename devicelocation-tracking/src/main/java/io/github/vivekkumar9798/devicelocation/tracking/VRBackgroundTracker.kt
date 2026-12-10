package io.github.vivekkumar9798.devicelocation.tracking

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import io.github.vivekkumar9798.devicelocation.VRDeviceLocationManager
import io.github.vivekkumar9798.devicelocation.tracking.model.TrackingOptions
import io.github.vivekkumar9798.devicelocation.tracking.model.TrackingState
import io.github.vivekkumar9798.devicelocation.tracking.service.LocationTrackingService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object VRBackgroundTracker {

    private val mutableState = MutableStateFlow(TrackingState())
    val state: StateFlow<TrackingState> = mutableState.asStateFlow()

    val isRunning: Boolean get() = mutableState.value.isRunning

    @JvmStatic
    fun start(context: Context, options: TrackingOptions = TrackingOptions()): Boolean {
        if (!VRDeviceLocationManager.hasPermission(context)) return false
        val intent = options.writeTo(Intent(context, LocationTrackingService::class.java))
        ContextCompat.startForegroundService(context, intent)
        return true
    }

    @JvmStatic
    fun stop(context: Context) {
        context.startService(
            Intent(context, LocationTrackingService::class.java).setAction(LocationTrackingService.ACTION_STOP)
        )
    }

    @JvmStatic
    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    internal fun publish(state: TrackingState) {
        mutableState.value = state
    }
}

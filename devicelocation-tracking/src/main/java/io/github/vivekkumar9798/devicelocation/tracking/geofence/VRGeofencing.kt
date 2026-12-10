package io.github.vivekkumar9798.devicelocation.tracking.geofence

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import io.github.vivekkumar9798.devicelocation.model.LocationError
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.concurrent.CopyOnWriteArraySet

object VRGeofencing {

    private const val REQUEST_CODE = 7_402
    private const val EVENT_BUFFER = 16

    private val listeners = CopyOnWriteArraySet<GeofenceListener>()
    private val mutableEvents = MutableSharedFlow<GeofenceEvent>(extraBufferCapacity = EVENT_BUFFER)
    val events: SharedFlow<GeofenceEvent> = mutableEvents.asSharedFlow()

    @JvmStatic
    fun addListener(listener: GeofenceListener) {
        listeners += listener
    }

    @JvmStatic
    fun removeListener(listener: GeofenceListener) {
        listeners -= listener
    }

    @JvmStatic
    fun hasBackgroundPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @JvmStatic
    fun hasFinePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @JvmStatic
    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    fun add(context: Context, geofences: List<VRGeofence>, callback: (Result<Unit>) -> Unit) {
        if (geofences.isEmpty()) {
            callback(Result.success(Unit))
            return
        }
        if (!hasFinePermission(context)) {
            callback(Result.failure(LocationError.PreciseLocationDenied()))
            return
        }
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences.map(::toPlayGeofence))
            .build()
        LocationServices.getGeofencingClient(context)
            .addGeofences(request, pendingIntent(context))
            .addOnSuccessListener { callback(Result.success(Unit)) }
            .addOnFailureListener { callback(Result.failure(LocationError.Unknown(it))) }
    }

    @JvmStatic
    fun remove(context: Context, ids: List<String>, callback: (Result<Unit>) -> Unit) {
        LocationServices.getGeofencingClient(context)
            .removeGeofences(ids)
            .addOnSuccessListener { callback(Result.success(Unit)) }
            .addOnFailureListener { callback(Result.failure(LocationError.Unknown(it))) }
    }

    @JvmStatic
    fun removeAll(context: Context, callback: (Result<Unit>) -> Unit) {
        LocationServices.getGeofencingClient(context)
            .removeGeofences(pendingIntent(context))
            .addOnSuccessListener { callback(Result.success(Unit)) }
            .addOnFailureListener { callback(Result.failure(LocationError.Unknown(it))) }
    }

    internal fun dispatch(event: GeofenceEvent) {
        mutableEvents.tryEmit(event)
        listeners.forEach { it.onGeofenceEvent(event) }
    }

    private fun toPlayGeofence(fence: VRGeofence): Geofence {
        var types = 0
        if (fence.notifyOnEnter) types = types or Geofence.GEOFENCE_TRANSITION_ENTER
        if (fence.notifyOnExit) types = types or Geofence.GEOFENCE_TRANSITION_EXIT
        if (fence.notifyOnDwell) types = types or Geofence.GEOFENCE_TRANSITION_DWELL
        return Geofence.Builder()
            .setRequestId(fence.id)
            .setCircularRegion(fence.latitude, fence.longitude, fence.radiusMeters)
            .setExpirationDuration(if (fence.expirationMillis < 0) Geofence.NEVER_EXPIRE else fence.expirationMillis)
            .setTransitionTypes(types)
            .setLoiteringDelay(fence.dwellDelayMillis)
            .build()
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, GeofenceBroadcastReceiver::class.java),
            flags,
        )
    }
}

package io.github.vivekkumar9798.devicelocation.tracking.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        val transition = when (event.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> GeofenceTransition.ENTER
            Geofence.GEOFENCE_TRANSITION_EXIT -> GeofenceTransition.EXIT
            Geofence.GEOFENCE_TRANSITION_DWELL -> GeofenceTransition.DWELL
            else -> return
        }
        val location = event.triggeringLocation
        VRGeofencing.dispatch(
            GeofenceEvent(
                geofenceIds = event.triggeringGeofences.orEmpty().map { it.requestId },
                transition = transition,
                latitude = location?.latitude,
                longitude = location?.longitude,
                timeMillis = System.currentTimeMillis(),
            )
        )
    }
}

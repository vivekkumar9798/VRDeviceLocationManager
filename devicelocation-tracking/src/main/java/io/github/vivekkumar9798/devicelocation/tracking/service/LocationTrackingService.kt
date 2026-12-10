package io.github.vivekkumar9798.devicelocation.tracking.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import io.github.vivekkumar9798.devicelocation.callback.LocationUpdateListener
import io.github.vivekkumar9798.devicelocation.client.VRLocationClient
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.distance.DistanceUtils
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.model.TrackingMode
import io.github.vivekkumar9798.devicelocation.model.VRLocation
import io.github.vivekkumar9798.devicelocation.utils.Cancellable
import io.github.vivekkumar9798.devicelocation.tracking.VRBackgroundTracker
import io.github.vivekkumar9798.devicelocation.tracking.model.TrackingOptions
import io.github.vivekkumar9798.devicelocation.tracking.model.TrackingState
import io.github.vivekkumar9798.devicelocation.tracking.model.TripPoint
import io.github.vivekkumar9798.devicelocation.tracking.sync.VRLocationSync
import io.github.vivekkumar9798.devicelocation.tracking.trip.TripStore

class LocationTrackingService : Service() {

    private val notification by lazy { TrackingNotification(this) }
    private val tripStore by lazy { TripStore(this) }
    private var request: Cancellable? = null
    private var options = TrackingOptions()
    private var tripId: String? = null
    private var lastPoint: TripPoint? = null
    private var pendingSync = mutableListOf<TripPoint>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTracking()
            return START_NOT_STICKY
        }
        options = TrackingOptions.from(intent)
        notification.ensureChannel()
        val initial = TrackingState(isRunning = true, startedAtMillis = System.currentTimeMillis())
        try {
            ServiceCompat.startForeground(
                this,
                TrackingNotification.NOTIFICATION_ID,
                notification.build(initial, options.notificationTitle),
                foregroundType(),
            )
        } catch (e: RuntimeException) {
            VRBackgroundTracker.publish(TrackingState(error = LocationError.Unknown(e)))
            stopSelf()
            return START_NOT_STICKY
        }
        if (request == null) startTracking(initial)
        return START_STICKY
    }

    private fun startTracking(initial: TrackingState) {
        tripId = if (options.recordTrip) tripStore.startOrResume() else null
        val resumed = tripId?.let(tripStore::read)
        lastPoint = resumed?.points?.lastOrNull()
        VRBackgroundTracker.publish(
            initial.copy(
                tripId = tripId,
                startedAtMillis = resumed?.startedAtMillis ?: initial.startedAtMillis,
                pointCount = resumed?.points?.size ?: 0,
                distanceMeters = resumed?.distanceMeters ?: 0.0,
            )
        )
        val config = LocationConfig(
            accuracy = options.accuracy,
            updateIntervalMillis = options.intervalMillis,
            minUpdateIntervalMillis = options.intervalMillis / 2,
            minUpdateDistanceMeters = options.minDistanceMeters,
            adaptiveUpdates = options.adaptiveUpdates,
            fetchAddressOnUpdates = false,
        )
        request = VRLocationClient(this, config).requestLocationUpdates(
            options.accuracy,
            object : LocationUpdateListener {
                override fun onLocationUpdate(location: VRLocation) = onLocation(location)

                override fun onLocationUpdateError(error: LocationError) {
                    VRBackgroundTracker.publish(VRBackgroundTracker.state.value.copy(error = error))
                    stopTracking()
                }

                override fun onTrackingModeChanged(mode: TrackingMode) {
                    VRBackgroundTracker.publish(VRBackgroundTracker.state.value.copy(mode = mode))
                }
            },
        )
    }

    private fun onLocation(location: VRLocation) {
        val point = TripPoint.from(location)
        val added = lastPoint?.let {
            DistanceUtils.distanceMeters(it.latitude, it.longitude, point.latitude, point.longitude)
        } ?: 0.0
        lastPoint = point
        tripId?.let { tripStore.append(it, point) }
        if (options.syncToServer) {
            pendingSync += point
            if (pendingSync.size >= SYNC_BATCH) flushSync()
        }
        val current = VRBackgroundTracker.state.value
        val state = current.copy(
            isRunning = true,
            pointCount = current.pointCount + 1,
            distanceMeters = current.distanceMeters + added,
            lastLocation = location,
            error = null,
        )
        VRBackgroundTracker.publish(state)
        notification.update(state, options.notificationTitle)
    }

    private fun flushSync() {
        if (pendingSync.isEmpty()) return
        VRLocationSync.enqueue(this, pendingSync.toList())
        pendingSync.clear()
    }

    private fun stopTracking() {
        request?.cancel()
        request = null
        flushSync()
        tripId?.let(tripStore::finish)
        tripId = null
        VRBackgroundTracker.publish(VRBackgroundTracker.state.value.copy(isRunning = false))
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun foregroundType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0

    override fun onDestroy() {
        request?.cancel()
        request = null
        flushSync()
        if (VRBackgroundTracker.state.value.isRunning) {
            VRBackgroundTracker.publish(VRBackgroundTracker.state.value.copy(isRunning = false))
        }
        super.onDestroy()
    }

    companion object {
        internal const val ACTION_STOP = "io.github.vivekkumar9798.devicelocation.tracking.STOP"
        private const val SYNC_BATCH = 10
    }
}

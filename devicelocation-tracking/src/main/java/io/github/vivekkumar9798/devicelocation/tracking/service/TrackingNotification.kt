package io.github.vivekkumar9798.devicelocation.tracking.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import io.github.vivekkumar9798.devicelocation.distance.DistanceUtils
import io.github.vivekkumar9798.devicelocation.tracking.R
import io.github.vivekkumar9798.devicelocation.tracking.model.TrackingState

internal class TrackingNotification(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.vrdl_tracking_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = context.getString(R.string.vrdl_tracking_channel_description) }
        manager.createNotificationChannel(channel)
    }

    fun build(state: TrackingState, title: String?): Notification {
        val text = if (state.pointCount == 0) {
            context.getString(R.string.vrdl_tracking_waiting)
        } else {
            val elapsed = System.currentTimeMillis() - (state.startedAtMillis ?: System.currentTimeMillis())
            context.getString(
                R.string.vrdl_tracking_progress,
                DistanceUtils.formatDistance(state.distanceMeters),
                DistanceUtils.formatDuration(elapsed),
            )
        }
        val stopIntent = PendingIntent.getService(
            context,
            REQUEST_STOP,
            Intent(context, LocationTrackingService::class.java).setAction(LocationTrackingService.ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, REQUEST_OPEN, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.vrdl_ic_tracking)
            .setContentTitle(title ?: context.getString(R.string.vrdl_tracking_title))
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(launchIntent)
            .addAction(R.drawable.vrdl_ic_stop, context.getString(R.string.vrdl_tracking_stop), stopIntent)
            .build()
    }

    fun update(state: TrackingState, title: String?) {
        manager.notify(NOTIFICATION_ID, build(state, title))
    }

    companion object {
        const val CHANNEL_ID = "vr_location_tracking"
        const val NOTIFICATION_ID = 7_401
        private const val REQUEST_STOP = 1
        private const val REQUEST_OPEN = 2
    }
}

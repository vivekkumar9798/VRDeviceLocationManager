package io.github.vivekkumar9798.devicelocation.tracking.model

import android.content.Intent
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy

data class TrackingOptions(
    val accuracy: LocationAccuracy = LocationAccuracy.HIGH,
    val intervalMillis: Long = 5_000L,
    val minDistanceMeters: Float = 10f,
    val adaptiveUpdates: Boolean = true,
    val recordTrip: Boolean = true,
    val syncToServer: Boolean = false,
    val notificationTitle: String? = null,
) {
    internal fun writeTo(intent: Intent): Intent = intent.apply {
        putExtra(KEY_ACCURACY, accuracy.name)
        putExtra(KEY_INTERVAL, intervalMillis)
        putExtra(KEY_DISTANCE, minDistanceMeters)
        putExtra(KEY_ADAPTIVE, adaptiveUpdates)
        putExtra(KEY_RECORD, recordTrip)
        putExtra(KEY_SYNC, syncToServer)
        putExtra(KEY_TITLE, notificationTitle)
    }

    internal companion object {
        private const val KEY_ACCURACY = "vrdl_accuracy"
        private const val KEY_INTERVAL = "vrdl_interval"
        private const val KEY_DISTANCE = "vrdl_distance"
        private const val KEY_ADAPTIVE = "vrdl_adaptive"
        private const val KEY_RECORD = "vrdl_record"
        private const val KEY_SYNC = "vrdl_sync"
        private const val KEY_TITLE = "vrdl_title"

        fun from(intent: Intent?): TrackingOptions {
            val defaults = TrackingOptions()
            if (intent == null) return defaults
            return TrackingOptions(
                accuracy = intent.getStringExtra(KEY_ACCURACY)
                    ?.let { name -> LocationAccuracy.entries.firstOrNull { it.name == name } }
                    ?: defaults.accuracy,
                intervalMillis = intent.getLongExtra(KEY_INTERVAL, defaults.intervalMillis),
                minDistanceMeters = intent.getFloatExtra(KEY_DISTANCE, defaults.minDistanceMeters),
                adaptiveUpdates = intent.getBooleanExtra(KEY_ADAPTIVE, defaults.adaptiveUpdates),
                recordTrip = intent.getBooleanExtra(KEY_RECORD, defaults.recordTrip),
                syncToServer = intent.getBooleanExtra(KEY_SYNC, defaults.syncToServer),
                notificationTitle = intent.getStringExtra(KEY_TITLE),
            )
        }
    }
}

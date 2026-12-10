package io.github.vivekkumar9798.devicelocation.config

import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import java.util.Locale

data class LocationConfig(
    val accuracy: LocationAccuracy = LocationAccuracy.HIGH,
    val timeoutMillis: Long = 15_000L,
    val maxLocationAgeMillis: Long = 30_000L,
    val fetchAddress: Boolean = true,
    val locale: Locale = Locale.getDefault(),
    val rejectMockLocations: Boolean = false,
    val requirePreciseLocation: Boolean = false,
    val showRationaleDialog: Boolean = true,
    val rationaleText: DialogText = DialogText(),
    val showSettingsDialog: Boolean = true,
    val settingsText: DialogText = DialogText(),
    val cacheLastLocation: Boolean = true,
    val updateIntervalMillis: Long = 5_000L,
    val minUpdateIntervalMillis: Long = 2_000L,
    val minUpdateDistanceMeters: Float = 0f,
    val fetchAddressOnUpdates: Boolean = false,
    val pauseUpdatesInBackground: Boolean = true,
    val filterJumps: Boolean = true,
    val smoothLocations: Boolean = true,
    val maxAcceptedAccuracyMeters: Float = 100f,
    val maxSpeedKmph: Float = 250f,
    val adaptiveUpdates: Boolean = false,
    val usePlatformFallback: Boolean = true,
    val forcePlatformEngine: Boolean = false,
)

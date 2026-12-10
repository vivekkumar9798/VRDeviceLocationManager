package io.github.vivekkumar9798.devicelocation

import android.content.Context
import android.content.Intent
import android.location.Location
import android.provider.Settings
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import io.github.vivekkumar9798.devicelocation.callback.LocationCallBacks
import io.github.vivekkumar9798.devicelocation.callback.LocationStateListener
import io.github.vivekkumar9798.devicelocation.callback.LocationUpdateListener
import io.github.vivekkumar9798.devicelocation.client.VRLocationClient
import io.github.vivekkumar9798.devicelocation.config.DialogText
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.core.LocationHost
import io.github.vivekkumar9798.devicelocation.core.LocationPreparer
import io.github.vivekkumar9798.devicelocation.gps.LocationStateObserver
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.model.PermissionLevel
import io.github.vivekkumar9798.devicelocation.model.TrackingMode
import io.github.vivekkumar9798.devicelocation.model.VRAddress
import io.github.vivekkumar9798.devicelocation.model.VRLocation
import io.github.vivekkumar9798.devicelocation.permission.LocationPermissionHelper
import io.github.vivekkumar9798.devicelocation.security.MockLocationDetector
import io.github.vivekkumar9798.devicelocation.settings.LocationSettingsHelper
import io.github.vivekkumar9798.devicelocation.utils.Cancellable
import io.github.vivekkumar9798.devicelocation.utils.LocationConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

class VRDeviceLocationManager private constructor(
    private val host: LocationHost,
    var callbacks: LocationCallBacks?,
    initialConfig: LocationConfig,
) {

    constructor(
        context: Context,
        callbacks: LocationCallBacks? = context as? LocationCallBacks,
        config: LocationConfig = LocationConfig(),
    ) : this(LocationHost.from(context), callbacks, config)

    constructor(
        fragment: Fragment,
        callbacks: LocationCallBacks? = fragment as? LocationCallBacks,
        config: LocationConfig = LocationConfig(),
    ) : this(LocationHost.from(fragment), callbacks, config)

    var config: LocationConfig = initialConfig
        set(value) {
            field = value
            if (clientDelegate.isInitialized()) client.config = value
        }

    private val instanceId = NEXT_ID.incrementAndGet()
    private val clientDelegate = lazy { VRLocationClient(host.activity, config) }
    private val client by clientDelegate
    private val permissionHelper by lazy {
        LocationPermissionHelper(host, LocationConstants.KEY_PERMISSION + instanceId)
    }
    private val settingsHelper by lazy {
        LocationSettingsHelper(host, LocationConstants.KEY_SETTINGS + instanceId)
    }
    private val preparer by lazy { LocationPreparer(host, permissionHelper, settingsHelper) }
    private val stateObserver by lazy { LocationStateObserver(host.activity) { settingsHelper.isLocationEnabled() } }

    private val activeRequests = mutableSetOf<Cancellable>()
    private var updatesListener: LocationUpdateListener? = null
    private var updatesRequest: Cancellable? = null
    private var updatesPaused = false
    private var stateListener: LocationStateListener? = null
    private var stateRegistration: Cancellable? = null

    val isTrackingLocation: Boolean
        get() = updatesListener != null

    val locationClient: VRLocationClient
        get() = client

    init {
        host.lifecycleOwner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                registerStateListener()
                if (updatesPaused) {
                    updatesPaused = false
                    updatesListener?.let { startUpdatesFor(it) }
                }
            }

            override fun onStop(owner: LifecycleOwner) {
                unregisterStateListener()
                if (updatesListener != null && config.pauseUpdatesInBackground) {
                    updatesRequest?.cancel()
                    updatesRequest = null
                    updatesPaused = true
                }
            }

            override fun onDestroy(owner: LifecycleOwner) {
                release()
            }
        })
    }

    fun isGpsEnabled(): Boolean = settingsHelper.isGpsEnabled()

    fun isLocationEnabled(): Boolean = settingsHelper.isLocationEnabled()

    fun isUsingPlayServices(): Boolean = client.isUsingPlayServices()

    fun hasLocationPermission(): Boolean = permissionHelper.hasPermission()

    fun isPermissionPermanentlyDenied(): Boolean = permissionHelper.isPermanentlyDenied()

    fun permissionLevel(): PermissionLevel = permissionHelper.permissionLevel()

    fun getCachedLocation(): VRLocation? = client.getCachedLocation()

    fun clearCachedLocation() = client.clearCachedLocation()

    fun setLocationStateListener(listener: LocationStateListener?) {
        unregisterStateListener()
        stateListener = listener
        registerStateListener()
    }

    fun observeLocationState(): Flow<Boolean> = callbackFlow {
        val registration = stateObserver.observe { trySend(it) }
        awaitClose { registration.cancel() }
    }.flowOn(Dispatchers.Main.immediate)

    fun openAppSettings() = permissionHelper.openAppSettings()

    fun openLocationSettings() {
        host.activity.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }

    fun isMockLocation(location: Location): Boolean = MockLocationDetector.isMock(location)

    fun searchAddress(query: String, maxResults: Int = 5, callback: (Result<List<VRAddress>>) -> Unit) =
        client.searchAddress(query, maxResults, callback)

    suspend fun searchAddress(query: String, maxResults: Int = 5): Result<List<VRAddress>> =
        client.searchAddress(query, maxResults)

    fun getAddress(latitude: Double, longitude: Double, callback: (VRAddress?) -> Unit) =
        client.getAddress(latitude, longitude, callback)

    suspend fun getAddress(latitude: Double, longitude: Double): VRAddress? = client.getAddress(latitude, longitude)

    fun createLocationRequest(accuracy: LocationAccuracy = config.accuracy) {
        val request = ChainedRequest()
        activeRequests += request
        requestCurrentLocation(
            request,
            accuracy,
            onSuccess = { result ->
                activeRequests -= request
                callbacks?.onLocationResult(result)
                callbacks?.onCurrentLocationFound(result.location, result.pincode)
            },
            onError = { error ->
                activeRequests -= request
                dispatchError(error)
            },
        )
    }

    fun createLocationRequestNetwork() = createLocationRequest(LocationAccuracy.BALANCED)

    suspend fun getCurrentLocation(accuracy: LocationAccuracy = config.accuracy): Result<VRLocation> =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                val request = ChainedRequest()
                activeRequests += request
                requestCurrentLocation(
                    request,
                    accuracy,
                    onSuccess = {
                        activeRequests -= request
                        if (continuation.isActive) continuation.resume(Result.success(it))
                    },
                    onError = {
                        activeRequests -= request
                        if (continuation.isActive) continuation.resume(Result.failure(it))
                    },
                )
                continuation.invokeOnCancellation {
                    request.cancel()
                    activeRequests -= request
                }
            }
        }

    fun startLocationUpdates(listener: LocationUpdateListener) {
        stopLocationUpdates()
        updatesListener = listener
        updatesPaused = false
        startUpdatesFor(listener)
    }

    fun stopLocationUpdates() {
        updatesRequest?.cancel()
        updatesRequest = null
        updatesListener = null
        updatesPaused = false
    }

    fun locationUpdates(accuracy: LocationAccuracy = config.accuracy): Flow<VRLocation> = callbackFlow {
        val request = ChainedRequest()
        activeRequests += request
        requestLocationUpdates(
            request,
            accuracy,
            object : LocationUpdateListener {
                override fun onLocationUpdate(location: VRLocation) {
                    trySend(location)
                }

                override fun onLocationUpdateError(error: LocationError) {
                    close(error)
                }
            },
        )
        awaitClose {
            request.cancel()
            activeRequests -= request
        }
    }.flowOn(Dispatchers.Main.immediate)

    fun release() {
        activeRequests.toList().forEach { it.cancel() }
        activeRequests.clear()
        stopLocationUpdates()
        unregisterStateListener()
        permissionHelper.release()
        settingsHelper.release()
    }

    private fun registerStateListener() {
        val listener = stateListener ?: return
        if (stateRegistration != null || !host.isActive()) return
        if (!host.lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        stateRegistration = stateObserver.observe { enabled -> listener.onLocationStateChanged(enabled) }
    }

    private fun unregisterStateListener() {
        stateRegistration?.cancel()
        stateRegistration = null
    }

    private fun startUpdatesFor(listener: LocationUpdateListener) {
        updatesRequest?.cancel()
        val request = ChainedRequest()
        updatesRequest = request
        requestLocationUpdates(
            request,
            config.accuracy,
            object : LocationUpdateListener {
                override fun onLocationUpdate(location: VRLocation) {
                    if (updatesListener === listener) listener.onLocationUpdate(location)
                }

                override fun onLocationUpdateError(error: LocationError) {
                    if (updatesListener === listener) {
                        stopLocationUpdates()
                        listener.onLocationUpdateError(error)
                    }
                }

                override fun onTrackingModeChanged(mode: TrackingMode) {
                    if (updatesListener === listener) listener.onTrackingModeChanged(mode)
                }
            },
        )
    }

    private fun requestCurrentLocation(
        request: ChainedRequest,
        accuracy: LocationAccuracy,
        onSuccess: (VRLocation) -> Unit,
        onError: (LocationError) -> Unit,
    ) {
        if (!host.isActive()) return
        val currentConfig = config
        preparer.prepare(
            currentConfig,
            accuracy,
            usePlayServices = client.isUsingPlayServices(),
            onReady = {
                if (request.isActive()) {
                    request.inner = client.fetchCurrentLocation(
                        accuracy,
                        onSuccess = { if (request.isActive()) onSuccess(it) },
                        onError = { if (request.isActive()) onError(it) },
                    )
                }
            },
            onError = { if (request.isActive()) onError(it) },
        )
    }

    private fun requestLocationUpdates(
        request: ChainedRequest,
        accuracy: LocationAccuracy,
        listener: LocationUpdateListener,
    ) {
        if (!host.isActive()) return
        val currentConfig = config
        preparer.prepare(
            currentConfig,
            accuracy,
            usePlayServices = client.isUsingPlayServices(),
            onReady = {
                if (request.isActive()) {
                    request.inner = client.requestLocationUpdates(
                        accuracy,
                        object : LocationUpdateListener {
                            override fun onLocationUpdate(location: VRLocation) {
                                if (request.isActive()) listener.onLocationUpdate(location)
                            }

                            override fun onLocationUpdateError(error: LocationError) {
                                if (request.isActive()) listener.onLocationUpdateError(error)
                            }

                            override fun onTrackingModeChanged(mode: TrackingMode) {
                                if (request.isActive()) listener.onTrackingModeChanged(mode)
                            }
                        },
                    )
                }
            },
            onError = { if (request.isActive()) listener.onLocationUpdateError(it) },
        )
    }

    private fun dispatchError(error: LocationError) {
        val target = callbacks ?: return
        when (error) {
            is LocationError.PermissionDenied,
            is LocationError.PermissionPermanentlyDenied -> target.onLocationPermissionDenied()
            is LocationError.GpsNotEnabled -> target.onGpsNotAllowedByUser()
            else -> target.onLocationError(error)
        }
    }

    private inner class ChainedRequest : Cancellable {
        private var cancelled = false
        var inner: Cancellable? = null

        fun isActive(): Boolean = !cancelled && host.isActive()

        override fun cancel() {
            cancelled = true
            inner?.cancel()
            inner = null
        }
    }

    class Builder private constructor(
        private val factory: (LocationCallBacks?, LocationConfig) -> VRDeviceLocationManager,
        private var callbacks: LocationCallBacks?,
    ) {

        constructor(context: Context) : this(
            { callbacks, config -> VRDeviceLocationManager(context, callbacks, config) },
            context as? LocationCallBacks,
        )

        constructor(fragment: Fragment) : this(
            { callbacks, config -> VRDeviceLocationManager(fragment, callbacks, config) },
            fragment as? LocationCallBacks,
        )

        private var config = LocationConfig()

        fun callbacks(callbacks: LocationCallBacks?) = apply { this.callbacks = callbacks }

        fun accuracy(accuracy: LocationAccuracy) = apply { config = config.copy(accuracy = accuracy) }

        fun timeout(millis: Long) = apply { config = config.copy(timeoutMillis = millis) }

        fun maxLocationAge(millis: Long) = apply { config = config.copy(maxLocationAgeMillis = millis) }

        fun fetchAddress(enabled: Boolean) = apply { config = config.copy(fetchAddress = enabled) }

        fun locale(locale: Locale) = apply { config = config.copy(locale = locale) }

        fun rejectMockLocations(reject: Boolean) = apply { config = config.copy(rejectMockLocations = reject) }

        fun requirePreciseLocation(require: Boolean) = apply {
            config = config.copy(requirePreciseLocation = require)
        }

        fun cacheLastLocation(enabled: Boolean) = apply { config = config.copy(cacheLastLocation = enabled) }

        fun filterJumps(
            enabled: Boolean,
            maxAccuracyMeters: Float = config.maxAcceptedAccuracyMeters,
            maxSpeedKmph: Float = config.maxSpeedKmph,
        ) = apply {
            config = config.copy(
                filterJumps = enabled,
                maxAcceptedAccuracyMeters = maxAccuracyMeters,
                maxSpeedKmph = maxSpeedKmph,
            )
        }

        fun smoothLocations(enabled: Boolean) = apply { config = config.copy(smoothLocations = enabled) }

        fun adaptiveUpdates(enabled: Boolean) = apply { config = config.copy(adaptiveUpdates = enabled) }

        fun usePlatformFallback(enabled: Boolean) = apply { config = config.copy(usePlatformFallback = enabled) }

        fun forcePlatformEngine(force: Boolean) = apply { config = config.copy(forcePlatformEngine = force) }

        fun rationaleDialog(show: Boolean, text: DialogText = DialogText()) = apply {
            config = config.copy(showRationaleDialog = show, rationaleText = text)
        }

        fun settingsDialog(show: Boolean, text: DialogText = DialogText()) = apply {
            config = config.copy(showSettingsDialog = show, settingsText = text)
        }

        fun updateInterval(intervalMillis: Long, fastestIntervalMillis: Long = intervalMillis / 2) = apply {
            config = config.copy(
                updateIntervalMillis = intervalMillis,
                minUpdateIntervalMillis = fastestIntervalMillis,
            )
        }

        fun minUpdateDistance(meters: Float) = apply { config = config.copy(minUpdateDistanceMeters = meters) }

        fun fetchAddressOnUpdates(enabled: Boolean) = apply {
            config = config.copy(fetchAddressOnUpdates = enabled)
        }

        fun pauseUpdatesInBackground(pause: Boolean) = apply {
            config = config.copy(pauseUpdatesInBackground = pause)
        }

        fun config(config: LocationConfig) = apply { this.config = config }

        fun build(): VRDeviceLocationManager = factory(callbacks, config)
    }

    companion object {
        private val NEXT_ID = AtomicInteger(0)

        @JvmStatic
        fun hasPermission(context: Context): Boolean = LocationPermissionHelper.hasPermission(context)

        @JvmStatic
        fun permissionLevel(context: Context): PermissionLevel = LocationPermissionHelper.permissionLevel(context)

        @JvmStatic
        fun getCachedLocation(context: Context): VRLocation? = VRLocationClient(context).getCachedLocation()
    }
}

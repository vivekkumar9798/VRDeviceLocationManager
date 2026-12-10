package io.github.vivekkumar9798.devicelocation.client

import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import io.github.vivekkumar9798.devicelocation.cache.LocationCache
import io.github.vivekkumar9798.devicelocation.callback.LocationUpdateListener
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.filter.LocationFilter
import io.github.vivekkumar9798.devicelocation.geocoder.AddressResolver
import io.github.vivekkumar9798.devicelocation.gps.LocationStateObserver
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.model.PermissionLevel
import io.github.vivekkumar9798.devicelocation.model.TrackingMode
import io.github.vivekkumar9798.devicelocation.model.VRAddress
import io.github.vivekkumar9798.devicelocation.model.VRLocation
import io.github.vivekkumar9798.devicelocation.permission.LocationPermissionHelper
import io.github.vivekkumar9798.devicelocation.power.AdaptiveTrackingController
import io.github.vivekkumar9798.devicelocation.provider.FusedLocationEngine
import io.github.vivekkumar9798.devicelocation.provider.LocationEngine
import io.github.vivekkumar9798.devicelocation.provider.PlatformLocationEngine
import io.github.vivekkumar9798.devicelocation.security.MockLocationDetector
import io.github.vivekkumar9798.devicelocation.utils.Cancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

class VRLocationClient(
    context: Context,
    var config: LocationConfig = LocationConfig(),
) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val fusedEngine by lazy { FusedLocationEngine(appContext) }
    private val platformEngine by lazy { PlatformLocationEngine(appContext) }
    private val addressResolver by lazy { AddressResolver(appContext) }
    private val cache by lazy { LocationCache(appContext) }

    fun hasPermission(): Boolean = LocationPermissionHelper.hasPermission(appContext)

    fun permissionLevel(): PermissionLevel = LocationPermissionHelper.permissionLevel(appContext)

    fun isLocationEnabled(): Boolean {
        val manager = appContext.getSystemService(LocationManager::class.java) ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    fun isPlayServicesAvailable(): Boolean =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(appContext) == ConnectionResult.SUCCESS

    fun isUsingPlayServices(): Boolean = !config.forcePlatformEngine && isPlayServicesAvailable()

    fun observeLocationEnabled(): Flow<Boolean> = callbackFlow {
        val registration = LocationStateObserver(appContext) { isLocationEnabled() }.observe { trySend(it) }
        awaitClose { registration.cancel() }
    }.flowOn(Dispatchers.Main.immediate)

    fun getCachedLocation(): VRLocation? = cache.read()

    fun clearCachedLocation() = cache.clear()

    fun fetchCurrentLocation(
        accuracy: LocationAccuracy = config.accuracy,
        onSuccess: (VRLocation) -> Unit,
        onError: (LocationError) -> Unit,
    ): Cancellable {
        val currentConfig = config
        val request = Request()
        val engine = readyEngine(currentConfig) { error -> post { if (request.isActive()) onError(error) } }
            ?: return request
        request.inner = try {
            engine.fetch(
                currentConfig,
                accuracy,
                onFound = { location ->
                    buildResult(location, currentConfig, currentConfig.fetchAddress, request::isActive, onSuccess, onError)
                },
                onError = { if (request.isActive()) onError(it) },
            )
        } catch (e: SecurityException) {
            post { if (request.isActive()) onError(LocationError.PermissionDenied()) }
            null
        }
        return request
    }

    fun requestLocationUpdates(
        accuracy: LocationAccuracy = config.accuracy,
        listener: LocationUpdateListener,
    ): Cancellable {
        val currentConfig = config
        val engine = readyEngine(currentConfig) { error -> post { listener.onLocationUpdateError(error) } }
            ?: return Cancellable.NONE
        return UpdatesSession(engine, currentConfig, accuracy, listener).also { it.start() }
    }

    suspend fun currentLocation(accuracy: LocationAccuracy = config.accuracy): Result<VRLocation> =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                val request = fetchCurrentLocation(
                    accuracy,
                    onSuccess = { if (continuation.isActive) continuation.resume(Result.success(it)) },
                    onError = { if (continuation.isActive) continuation.resume(Result.failure(it)) },
                )
                continuation.invokeOnCancellation { request.cancel() }
            }
        }

    fun locationUpdates(accuracy: LocationAccuracy = config.accuracy): Flow<VRLocation> = callbackFlow {
        val request = requestLocationUpdates(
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
        awaitClose { request.cancel() }
    }.flowOn(Dispatchers.Main.immediate)

    fun searchAddress(query: String, maxResults: Int = DEFAULT_SEARCH_RESULTS, callback: (Result<List<VRAddress>>) -> Unit) {
        addressResolver.search(query, maxResults, config.locale) { addresses ->
            callback(
                if (addresses != null) {
                    Result.success(addresses)
                } else {
                    Result.failure(LocationError.LocationUnavailable())
                }
            )
        }
    }

    suspend fun searchAddress(query: String, maxResults: Int = DEFAULT_SEARCH_RESULTS): Result<List<VRAddress>> =
        suspendCancellableCoroutine { continuation ->
            searchAddress(query, maxResults) { if (continuation.isActive) continuation.resume(it) }
        }

    fun getAddress(latitude: Double, longitude: Double, callback: (VRAddress?) -> Unit) {
        val location = Location(ADDRESS_PROVIDER).apply {
            this.latitude = latitude
            this.longitude = longitude
        }
        addressResolver.resolve(location, config.locale, callback)
    }

    suspend fun getAddress(latitude: Double, longitude: Double): VRAddress? =
        suspendCancellableCoroutine { continuation ->
            getAddress(latitude, longitude) { if (continuation.isActive) continuation.resume(it) }
        }

    private fun readyEngine(config: LocationConfig, onError: (LocationError) -> Unit): LocationEngine? {
        val engine = engineFor(config)
        when {
            engine == null -> onError(
                LocationError.PlayServicesUnavailable(
                    GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(appContext)
                )
            )
            !hasPermission() -> onError(LocationError.PermissionDenied())
            config.requirePreciseLocation && permissionLevel() != PermissionLevel.PRECISE ->
                onError(LocationError.PreciseLocationDenied())
            !isLocationEnabled() -> onError(LocationError.GpsNotEnabled())
            else -> return engine
        }
        return null
    }

    private fun engineFor(config: LocationConfig): LocationEngine? = when {
        !config.forcePlatformEngine && isPlayServicesAvailable() -> fusedEngine
        config.forcePlatformEngine || config.usePlatformFallback -> platformEngine
        else -> null
    }

    private fun buildResult(
        location: Location,
        config: LocationConfig,
        withAddress: Boolean,
        isActive: () -> Boolean,
        onSuccess: (VRLocation) -> Unit,
        onError: (LocationError) -> Unit,
    ) {
        if (!isActive()) return
        val isMock = MockLocationDetector.isMock(location)
        if (isMock && config.rejectMockLocations) {
            onError(LocationError.MockLocationDetected(location))
            return
        }
        val isPrecise = permissionLevel() == PermissionLevel.PRECISE
        val deliver: (VRLocation) -> Unit = { result ->
            if (config.cacheLastLocation && !result.isMock) cache.save(result)
            onSuccess(result)
        }
        if (!withAddress) {
            deliver(VRLocation(location, null, isMock, isPrecise))
            return
        }
        addressResolver.resolve(location, config.locale) { address ->
            if (isActive()) deliver(VRLocation(location, address, isMock, isPrecise))
        }
    }

    private fun post(action: () -> Unit) {
        mainHandler.post(action)
    }

    private class Request : Cancellable {
        var inner: Cancellable? = null
        private var active = true

        fun isActive(): Boolean = active

        override fun cancel() {
            active = false
            inner?.cancel()
            inner = null
        }
    }

    private inner class UpdatesSession(
        private val engine: LocationEngine,
        private val config: LocationConfig,
        private val accuracy: LocationAccuracy,
        private val listener: LocationUpdateListener,
    ) : Cancellable {

        private val filter = LocationFilter(
            if (permissionLevel() == PermissionLevel.APPROXIMATE) {
                config.copy(maxAcceptedAccuracyMeters = Float.MAX_VALUE)
            } else {
                config
            }
        )
        private val adaptive = AdaptiveTrackingController(appContext, config.adaptiveUpdates)
        private var engineRequest: Cancellable? = null
        private var firstFixRequest: Cancellable? = null
        private var receivedAny = false
        private var mode = TrackingMode.NORMAL
        private var active = true

        fun start() {
            if (!receivedAny && firstFixRequest == null) requestFirstFix()
            engineRequest?.cancel()
            engineRequest = try {
                engine.startUpdates(
                    AdaptiveTrackingController.configFor(config, mode),
                    AdaptiveTrackingController.accuracyFor(accuracy, mode),
                    onUpdate = ::onRawLocation,
                    onError = { if (active) listener.onLocationUpdateError(it) },
                )
            } catch (e: SecurityException) {
                post { if (active) listener.onLocationUpdateError(LocationError.PermissionDenied()) }
                null
            }
        }

        private fun requestFirstFix() {
            firstFixRequest = try {
                engine.fetch(
                    config,
                    accuracy,
                    onFound = { if (!receivedAny) onRawLocation(it) },
                    onError = {},
                )
            } catch (e: SecurityException) {
                null
            }
        }

        private fun onRawLocation(raw: Location) {
            if (!active) return
            receivedAny = true
            firstFixRequest?.cancel()
            firstFixRequest = null
            val location = filter.process(raw) ?: return
            val newMode = adaptive.evaluate(location)
            if (newMode != mode) {
                mode = newMode
                listener.onTrackingModeChanged(newMode)
                start()
            }
            buildResult(
                location,
                config,
                config.fetchAddressOnUpdates,
                { active },
                listener::onLocationUpdate,
                listener::onLocationUpdateError,
            )
        }

        override fun cancel() {
            active = false
            firstFixRequest?.cancel()
            firstFixRequest = null
            engineRequest?.cancel()
            engineRequest = null
        }
    }

    private companion object {
        const val DEFAULT_SEARCH_RESULTS = 5
        const val ADDRESS_PROVIDER = "vr_address"
    }
}

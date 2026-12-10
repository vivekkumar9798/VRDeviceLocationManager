package com.tecorb.vrdevicelocationmanager.ui.advanced

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.tecorb.vrdevicelocationmanager.R
import com.tecorb.vrdevicelocationmanager.databinding.ActivityAdvancedBinding
import com.tecorb.vrdevicelocationmanager.ui.common.UiAnimations
import io.github.vivekkumar9798.devicelocation.VRDeviceLocationManager
import io.github.vivekkumar9798.devicelocation.client.VRLocationClient
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.distance.DistanceUtils
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.model.TrackingMode
import io.github.vivekkumar9798.devicelocation.model.VRLocation
import io.github.vivekkumar9798.devicelocation.tracking.VRBackgroundTracker
import io.github.vivekkumar9798.devicelocation.tracking.geofence.GeofenceEvent
import io.github.vivekkumar9798.devicelocation.tracking.geofence.GeofenceTransition
import io.github.vivekkumar9798.devicelocation.tracking.geofence.VRGeofence
import io.github.vivekkumar9798.devicelocation.tracking.geofence.VRGeofencing
import io.github.vivekkumar9798.devicelocation.tracking.model.TrackingOptions
import io.github.vivekkumar9798.devicelocation.tracking.model.TrackingState
import io.github.vivekkumar9798.devicelocation.tracking.sync.SyncStatus
import io.github.vivekkumar9798.devicelocation.tracking.sync.VRLocationSync
import io.github.vivekkumar9798.devicelocation.tracking.trip.VRTrips
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale

class AdvancedActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdvancedBinding
    private lateinit var locationManager: VRDeviceLocationManager
    private val hindiClient by lazy {
        VRLocationClient(this, LocationConfig(locale = Locale.forLanguageTag(HINDI_LOCALE)))
    }
    private val geofenceEvents = ArrayDeque<String>()

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        startBackgroundTracking()
    }

    private val backgroundPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        updateGeofenceButtons()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        binding = ActivityAdvancedBinding.inflate(layoutInflater)
        setContentView(binding.root)
        locationManager = VRDeviceLocationManager.Builder(this)
            .callbacks(null)
            .fetchAddress(false)
            .build()
        applyInsets()
        setupEngine()
        setupSearch()
        setupHindi()
        setupBackground()
        setupTrips()
        setupGeofence()
        observeState()
        UiAnimations.entrance(
            binding.cardEngine,
            binding.cardSearch,
            binding.cardHindi,
            binding.cardBackground,
            binding.cardTrips,
            binding.cardGeofence,
        )
    }

    override fun onResume() {
        super.onResume()
        updateEngineLabel()
        updateTrips()
        updateGeofenceButtons()
        VRLocationSync.pendingCount(this)
    }

    private fun applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.header.updatePadding(top = bars.top)
            binding.scrollView.updatePadding(bottom = bars.bottom)
            binding.statusBarScrim.updateLayoutParams { height = bars.top }
            insets
        }
        binding.scrollView.setOnScrollChangeListener(
            NestedScrollView.OnScrollChangeListener { _, _, scrollY, _, _ ->
                binding.statusBarScrim.alpha = (scrollY / binding.header.height.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            }
        )
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun setupEngine() {
        binding.switchPlatform.setOnCheckedChangeListener { _, checked ->
            locationManager.config = locationManager.config.copy(forcePlatformEngine = checked)
            updateEngineLabel()
        }
        binding.btnEngineFetch.setOnClickListener { fetchWithEngine() }
    }

    private fun updateEngineLabel() {
        binding.tvEngine.setText(
            if (locationManager.isUsingPlayServices()) R.string.engine_play else R.string.engine_platform
        )
    }

    private fun fetchWithEngine() {
        binding.btnEngineFetch.isEnabled = false
        lifecycleScope.launch {
            val result = locationManager.getCurrentLocation()
            binding.btnEngineFetch.isEnabled = true
            result.onSuccess { location ->
                showResult(
                    binding.tvEngineResult,
                    getString(
                        R.string.engine_result,
                        COORDINATE_FORMAT.format(Locale.US, location.latitude),
                        COORDINATE_FORMAT.format(Locale.US, location.longitude),
                        DistanceUtils.formatDistance(location.accuracyMeters.toDouble()),
                    ) + "\n" + getString(
                        if (locationManager.isUsingPlayServices()) R.string.engine_play else R.string.engine_platform
                    ),
                )
            }.onFailure { showResult(binding.tvEngineResult, errorText(it)) }
        }
    }

    private fun setupSearch() {
        binding.btnSearch.setOnClickListener { search() }
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                search()
                true
            } else {
                false
            }
        }
    }

    private fun search() {
        val query = binding.etSearch.text?.toString()?.trim().orEmpty()
        if (query.isEmpty()) {
            UiAnimations.shake(binding.tilSearch)
            return
        }
        getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
        binding.etSearch.clearFocus()
        showResult(binding.tvSearchResults, getString(R.string.search_searching))
        lifecycleScope.launch {
            val here = locationManager.getCachedLocation()
            locationManager.searchAddress(query, SEARCH_RESULTS)
                .onSuccess { addresses ->
                    val text = if (addresses.isEmpty()) {
                        getString(R.string.search_empty)
                    } else {
                        addresses.mapIndexed { index, address ->
                            val distance = here?.distanceTo(address.latitude, address.longitude)
                                ?.let { getString(R.string.search_result_distance, DistanceUtils.formatDistance(it)) }
                            buildString {
                                append(index + 1).append(". ").append(address.fullAddress)
                                append("\n    ")
                                append(COORDINATE_FORMAT.format(Locale.US, address.latitude)).append(", ")
                                append(COORDINATE_FORMAT.format(Locale.US, address.longitude))
                                distance?.let { append("  ·  ").append(it) }
                            }
                        }.joinToString("\n\n")
                    }
                    showResult(binding.tvSearchResults, text)
                }
                .onFailure { showResult(binding.tvSearchResults, getString(R.string.search_failed)) }
        }
    }

    private fun setupHindi() {
        binding.btnHindi.setOnClickListener { showHindiAddress() }
    }

    private fun showHindiAddress() {
        showResult(binding.tvHindiAddress, getString(R.string.hindi_loading))
        lifecycleScope.launch {
            val location = locationManager.getCachedLocation()
                ?: locationManager.getCurrentLocation().getOrElse {
                    showResult(binding.tvHindiAddress, errorText(it))
                    return@launch
                }
            val address = hindiClient.getAddress(location.latitude, location.longitude)
            showResult(binding.tvHindiAddress, address?.fullAddress ?: getString(R.string.hindi_failed))
        }
    }

    private fun setupBackground() {
        binding.btnBackground.setOnClickListener {
            if (VRBackgroundTracker.isRunning) {
                VRBackgroundTracker.stop(this)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !VRBackgroundTracker.hasNotificationPermission(this)
            ) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                startBackgroundTracking()
            }
        }
    }

    private fun startBackgroundTracking() {
        if (!locationManager.hasLocationPermission()) {
            lifecycleScope.launch {
                locationManager.getCurrentLocation()
                    .onSuccess { startBackgroundTracking() }
                    .onFailure { showResult(binding.tvBackgroundState, errorText(it)) }
            }
            return
        }
        val options = TrackingOptions(
            adaptiveUpdates = binding.switchAdaptive.isChecked,
            syncToServer = binding.switchSync.isChecked,
            notificationTitle = getString(R.string.app_name),
        )
        if (!VRBackgroundTracker.start(this, options)) {
            showResult(binding.tvBackgroundState, getString(R.string.background_need_permission))
        }
    }

    private fun renderTracking(state: TrackingState) {
        binding.btnBackground.setText(if (state.isRunning) R.string.background_stop else R.string.background_start)
        binding.btnBackground.setIconResource(if (state.isRunning) R.drawable.ic_gps_off else R.drawable.ic_navigation)
        binding.switchAdaptive.isEnabled = !state.isRunning
        binding.switchSync.isEnabled = !state.isRunning
        val text = when {
            state.error != null -> errorText(state.error!!)
            state.isRunning -> getString(
                R.string.background_state,
                DistanceUtils.formatDistance(state.distanceMeters),
                resources.getQuantityString(R.plurals.points_count, state.pointCount, state.pointCount),
                getString(modeText(state.mode)),
            ) + (state.lastLocation?.let { "\n" + coordinates(it) }.orEmpty()) +
                (if (VRBackgroundTracker.hasNotificationPermission(this)) "" else "\n" + getString(R.string.background_no_notification))
            else -> getString(R.string.background_idle)
        }
        showResult(binding.tvBackgroundState, text)
        if (!state.isRunning) updateTrips()
    }

    private fun modeText(mode: TrackingMode): Int = when (mode) {
        TrackingMode.NORMAL -> R.string.mode_normal
        TrackingMode.STATIONARY -> R.string.mode_stationary
        TrackingMode.LOW_BATTERY -> R.string.mode_low_battery
    }

    private fun setupTrips() {
        binding.btnExportGpx.setOnClickListener { exportLastTrip() }
        binding.btnSyncNow.setOnClickListener { VRLocationSync.syncNow(this) }
    }

    private fun updateTrips() {
        val trips = VRTrips.list(this)
        binding.tvTripCount.text = resources.getQuantityString(R.plurals.trips_count, trips.size, trips.size)
        val last = trips.firstOrNull { it.points.isNotEmpty() }
        binding.tvTripSummary.text = last?.let {
            getString(
                R.string.trips_summary,
                DistanceUtils.formatDistance(it.distanceMeters),
                DistanceUtils.formatDuration(it.durationMillis),
                AVERAGE_FORMAT.format(Locale.US, it.averageSpeedKmph),
                resources.getQuantityString(R.plurals.points_count, it.points.size, it.points.size),
            )
        } ?: getString(R.string.trips_empty)
        binding.btnExportGpx.isEnabled = last != null
    }

    private fun exportLastTrip() {
        val trip = VRTrips.list(this).firstOrNull { it.points.isNotEmpty() } ?: return
        val file = VRTrips.exportGpx(this, trip)
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        val share = Intent(Intent.ACTION_SEND)
            .setType(GPX_MIME)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(share, getString(R.string.trips_share)))
    }

    private fun renderSync(status: SyncStatus) {
        binding.tvSyncState.text = if (status.isSyncing) {
            getString(R.string.sync_running)
        } else {
            getString(R.string.sync_state, status.pendingCount.toString(), status.uploadedCount.toString())
        }
        binding.btnSyncNow.isEnabled = status.pendingCount > 0 && !status.isSyncing
    }

    private fun setupGeofence() {
        binding.btnBackgroundPermission.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                backgroundPermission.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            }
        }
        binding.btnAddFence.setOnClickListener { addFence() }
        binding.btnRemoveFence.setOnClickListener {
            VRGeofencing.removeAll(this) { showGeofenceMessage(getString(R.string.geofence_removed)) }
        }
    }

    private fun updateGeofenceButtons() {
        val allowed = VRGeofencing.hasBackgroundPermission(this)
        binding.btnBackgroundPermission.isVisible = !allowed
        binding.btnAddFence.isEnabled = allowed
    }

    @SuppressLint("MissingPermission")
    private fun addFence() {
        if (!VRGeofencing.hasFinePermission(this) || !VRGeofencing.hasBackgroundPermission(this)) {
            showGeofenceMessage(getString(R.string.geofence_need_background))
            return
        }
        lifecycleScope.launch {
            val here = locationManager.getCachedLocation() ?: locationManager.getCurrentLocation().getOrNull()
            if (here == null) {
                showGeofenceMessage(getString(R.string.geofence_no_location))
                return@launch
            }
            val fence = VRGeofence(FENCE_ID, here.latitude, here.longitude, FENCE_RADIUS, notifyOnDwell = true)
            VRGeofencing.add(this@AdvancedActivity, listOf(fence)) { result ->
                result.onSuccess {
                    showGeofenceMessage(
                        getString(
                            R.string.geofence_added,
                            COORDINATE_FORMAT.format(Locale.US, here.latitude),
                            COORDINATE_FORMAT.format(Locale.US, here.longitude),
                        )
                    )
                }.onFailure {
                    showGeofenceMessage(getString(R.string.geofence_failed, errorText(it)))
                }
            }
        }
    }

    private fun onGeofenceEvent(event: GeofenceEvent) {
        val transition = when (event.transition) {
            GeofenceTransition.ENTER -> R.string.transition_enter
            GeofenceTransition.EXIT -> R.string.transition_exit
            GeofenceTransition.DWELL -> R.string.transition_dwell
        }
        showGeofenceMessage(
            getString(
                R.string.geofence_event,
                getString(transition),
                event.geofenceIds.joinToString(),
                DateFormat.getTimeFormat(this).format(Date(event.timeMillis)),
            )
        )
    }

    private fun showGeofenceMessage(message: String) {
        geofenceEvents.addFirst(message)
        while (geofenceEvents.size > MAX_GEOFENCE_LINES) geofenceEvents.removeLast()
        showResult(binding.tvGeofenceEvents, geofenceEvents.joinToString("\n"))
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { VRBackgroundTracker.state.collect(::renderTracking) }
                launch { VRLocationSync.status.collect(::renderSync) }
                launch { VRGeofencing.events.collect(::onGeofenceEvent) }
            }
        }
    }

    private fun showResult(view: TextView, text: String) {
        val wasVisible = view.isVisible
        if (wasVisible) UiAnimations.changeText(view, text) else view.text = text
        if (!wasVisible) UiAnimations.reveal(view)
    }

    private fun coordinates(location: VRLocation): String =
        COORDINATE_FORMAT.format(Locale.US, location.latitude) + ", " +
            COORDINATE_FORMAT.format(Locale.US, location.longitude)

    private fun errorText(error: Throwable): String = when (error) {
        is LocationError.PermissionDenied,
        is LocationError.PermissionPermanentlyDenied -> getString(R.string.error_permission_message)
        is LocationError.GpsNotEnabled -> getString(R.string.error_gps_message)
        is LocationError.PreciseLocationDenied -> getString(R.string.error_precise_message)
        is LocationError.Timeout -> getString(R.string.error_timeout_message)
        else -> error.message ?: getString(R.string.error_generic_title)
    }

    private companion object {
        const val HINDI_LOCALE = "hi-IN"
        const val COORDINATE_FORMAT = "%.5f"
        const val AVERAGE_FORMAT = "%.1f"
        const val SEARCH_RESULTS = 3
        const val GPX_MIME = "application/gpx+xml"
        const val FENCE_ID = "Home"
        const val FENCE_RADIUS = 150f
        const val MAX_GEOFENCE_LINES = 6
    }
}

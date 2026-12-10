package com.tecorb.vrdevicelocationmanager.ui.main

import android.animation.Animator
import android.animation.ValueAnimator
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.os.Bundle
import android.text.format.DateFormat
import android.widget.CompoundButton
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.lifecycleScope
import com.tecorb.vrdevicelocationmanager.R
import com.tecorb.vrdevicelocationmanager.databinding.ActivityMainBinding
import com.tecorb.vrdevicelocationmanager.databinding.ItemInfoRowBinding
import com.tecorb.vrdevicelocationmanager.ui.advanced.AdvancedActivity
import com.tecorb.vrdevicelocationmanager.ui.common.Accent
import com.tecorb.vrdevicelocationmanager.ui.common.UiAnimations
import com.tecorb.vrdevicelocationmanager.ui.common.setValue
import com.tecorb.vrdevicelocationmanager.ui.common.setup
import com.tecorb.vrdevicelocationmanager.ui.compose.ComposeDemoActivity
import io.github.vivekkumar9798.devicelocation.VRDeviceLocationManager
import io.github.vivekkumar9798.devicelocation.callback.LocationCallBacks
import io.github.vivekkumar9798.devicelocation.callback.LocationUpdateListener
import io.github.vivekkumar9798.devicelocation.distance.DistanceUtils
import io.github.vivekkumar9798.devicelocation.model.LocationAccuracy
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.model.PermissionLevel
import io.github.vivekkumar9798.devicelocation.model.VRLocation
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), LocationCallBacks {

    private lateinit var binding: ActivityMainBinding
    private lateinit var locationManager: VRDeviceLocationManager

    @StringRes
    private var currentSource = R.string.source_gps
    private var retryAction: (() -> Unit)? = null
    private var lastResult: VRLocation? = null
    private var updateCount = 0
    private var travelledMeters = 0.0
    private var previousTrackPoint: VRLocation? = null

    private var statusPulse: Animator? = null
    private var trackingPulse: Animator? = null
    private var gradientAnimator: ValueAnimator? = null
    private var currentStatusIcon = 0
    private var currentGradient = IntArray(2)
    private val statusBackground = GradientDrawable(GradientDrawable.Orientation.TL_BR, IntArray(2))
    private var gpsEnabled: Boolean? = null
    private var waitingFor: WaitingFor? = null

    private val trackingSwitchListener = CompoundButton.OnCheckedChangeListener { _, checked ->
        if (checked) startTracking() else stopTracking()
    }

    private val trackingListener = object : LocationUpdateListener {
        override fun onLocationUpdate(location: VRLocation) {
            updateCount++
            previousTrackPoint?.let { travelledMeters += location.distanceTo(it) }
            previousTrackPoint = location
            showResult(location, R.string.source_tracking)
            stopStatusPulse()
            setStatus(
                R.drawable.ic_route,
                StatusTone.SUCCESS,
                getString(R.string.status_tracking_title),
                getString(R.string.status_tracking_message, updateCount, formatTime(location.location)),
            )
        }

        override fun onLocationUpdateError(error: LocationError) {
            setTrackingChecked(false)
            showError(error) { binding.switchTracking.isChecked = true }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()

        locationManager = VRDeviceLocationManager.Builder(this)
            .accuracy(LocationAccuracy.HIGH)
            .timeout(15_000)
            .fetchAddress(true)
            .updateInterval(5_000)
            .minUpdateDistance(5f)
            .fetchAddressOnUpdates(true)
            .filterJumps(enabled = true, maxAccuracyMeters = 100f, maxSpeedKmph = 250f)
            .smoothLocations(true)
            .cacheLastLocation(true)
            .build()

        binding.statusContent.background = statusBackground
        binding.scroll.setOnScrollChangeListener(
            NestedScrollView.OnScrollChangeListener { _, _, scrollY, _, _ ->
                val fadeStart = binding.header.height / 3f
                val fadeRange = binding.header.height / 3f
                binding.statusBarScrim.alpha = ((scrollY - fadeStart) / fadeRange).coerceIn(0f, 1f)
            }
        )
        setupRows()
        setupActions()
        locationManager.setLocationStateListener(::updateGpsChip)

        val cached = locationManager.getCachedLocation()
        if (cached != null) showCached(cached) else showIdle()

        if (savedInstanceState == null) {
            UiAnimations.entrance(binding.header, binding.cardStatus, binding.cardActions)
        }
    }

    override fun onResume() {
        super.onResume()
        updatePermissionChip()
        val ready = when (waitingFor) {
            WaitingFor.PERMISSION -> locationManager.hasLocationPermission()
            WaitingFor.PRECISE -> locationManager.permissionLevel() == PermissionLevel.PRECISE
            else -> false
        }
        if (ready) resumeWaitingAction()
    }

    private fun resumeWaitingAction() {
        waitingFor = null
        retryAction?.invoke() ?: showIdle()
    }

    override fun onDestroy() {
        statusPulse?.cancel()
        trackingPulse?.cancel()
        gradientAnimator?.cancel()
        super.onDestroy()
    }

    override fun onLocationResult(result: VRLocation) {
        showFound(result, currentSource)
    }

    override fun onCurrentLocationFound(location: Location, pincode: String) = Unit

    override fun onGpsNotAllowedByUser() {
        showError(LocationError.GpsNotEnabled(), retryAction)
    }

    override fun onLocationPermissionDenied() {
        val error = if (locationManager.isPermissionPermanentlyDenied()) {
            LocationError.PermissionPermanentlyDenied()
        } else {
            LocationError.PermissionDenied()
        }
        showError(error, retryAction)
    }

    override fun onLocationError(error: LocationError) {
        showError(error, retryAction)
    }

    private fun applyInsets() {
        val headerTop = binding.header.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            binding.header.updatePadding(top = headerTop + bars.top)
            binding.statusBarScrim.updateLayoutParams { height = bars.top }
            binding.scroll.updatePadding(left = bars.left, right = bars.right, bottom = bars.bottom)
            insets
        }
    }

    private fun setupRows() {
        binding.rowLatitude.setup(R.drawable.ic_north, R.string.label_latitude, Accent.BLUE)
        binding.rowLongitude.setup(R.drawable.ic_east, R.string.label_longitude, Accent.BLUE)
        binding.rowAccuracy.setup(R.drawable.ic_gps, R.string.label_accuracy, Accent.RED)
        binding.rowSpeed.setup(R.drawable.ic_speed, R.string.label_speed, Accent.ORANGE)
        binding.rowDirection.setup(R.drawable.ic_navigation, R.string.label_direction, Accent.TEAL)
        binding.rowAltitude.setup(R.drawable.ic_terrain, R.string.label_altitude, Accent.GREEN)
        binding.rowPermission.setup(R.drawable.ic_lock, R.string.label_permission, Accent.PINK)
        binding.rowSource.setup(R.drawable.ic_satellite, R.string.label_source, Accent.PURPLE)
        binding.rowTime.setup(R.drawable.ic_time, R.string.label_time, Accent.AMBER)
        binding.rowDistance.setup(R.drawable.ic_ruler, R.string.label_distance, Accent.PINK)
        binding.rowCity.setup(R.drawable.ic_city, R.string.label_city, Accent.BLUE)
        binding.rowState.setup(R.drawable.ic_flag, R.string.label_state, Accent.PURPLE)
        binding.rowCountry.setup(R.drawable.ic_globe, R.string.label_country, Accent.TEAL)
        binding.rowPincode.setup(R.drawable.ic_mail, R.string.label_pincode, Accent.ORANGE)
    }

    private fun setupActions() {
        binding.btnGps.setOnClickListener { requestWithCallbacks(R.string.source_gps) }
        binding.btnNetwork.setOnClickListener { requestWithCallbacks(R.string.source_network) }
        binding.btnCoroutine.setOnClickListener { requestWithCoroutine() }
        binding.switchTracking.setOnCheckedChangeListener(trackingSwitchListener)
        binding.btnCopy.setOnClickListener { copyAddress() }
        binding.btnMaps.setOnClickListener { openInMaps() }
        binding.btnAdvanced.setOnClickListener { startActivity(Intent(this, AdvancedActivity::class.java)) }
        binding.btnCompose.setOnClickListener { startActivity(Intent(this, ComposeDemoActivity::class.java)) }
    }

    private fun requestWithCallbacks(@StringRes source: Int) {
        setTrackingChecked(false)
        currentSource = source
        retryAction = { requestWithCallbacks(source) }
        showLoading(source)
        if (source == R.string.source_network) {
            locationManager.createLocationRequestNetwork()
        } else {
            locationManager.createLocationRequest()
        }
    }

    private fun requestWithCoroutine() {
        setTrackingChecked(false)
        currentSource = R.string.source_coroutine
        retryAction = ::requestWithCoroutine
        showLoading(R.string.source_coroutine)
        lifecycleScope.launch {
            locationManager.getCurrentLocation()
                .onSuccess { showFound(it, R.string.source_coroutine) }
                .onFailure { error ->
                    val locationError = error as? LocationError ?: LocationError.Unknown(error)
                    if (locationError is LocationError.PermissionDenied && locationManager.isPermissionPermanentlyDenied()) {
                        showError(LocationError.PermissionPermanentlyDenied(), retryAction)
                    } else {
                        showError(locationError, retryAction)
                    }
                }
        }
    }

    private fun startTracking() {
        updateCount = 0
        travelledMeters = 0.0
        previousTrackPoint = null
        retryAction = { binding.switchTracking.isChecked = true }
        setButtonsEnabled(true)
        setProgressVisible(true)
        startStatusPulse()
        startTrackingPulse()
        setStatus(
            R.drawable.ic_route,
            StatusTone.LOADING,
            getString(R.string.status_tracking_title),
            getString(R.string.status_tracking_waiting),
        )
        UiAnimations.changeText(binding.tvTrackingInfo, getString(R.string.status_tracking_waiting))
        locationManager.startLocationUpdates(trackingListener)
    }

    private fun showTrackingPaused(paused: Boolean) {
        if (paused) {
            stopStatusPulse()
            setStatus(
                R.drawable.ic_gps_off,
                StatusTone.ERROR,
                getString(R.string.status_tracking_paused_title),
                getString(R.string.status_tracking_paused_message),
            )
        } else {
            startStatusPulse()
            setStatus(
                R.drawable.ic_route,
                StatusTone.LOADING,
                getString(R.string.status_tracking_title),
                getString(R.string.status_tracking_waiting),
            )
        }
    }

    private fun stopTracking() {
        locationManager.stopLocationUpdates()
        stopTrackingPulse()
        stopStatusPulse()
        setProgressVisible(false)
        UiAnimations.changeText(binding.tvTrackingInfo, getString(R.string.live_tracking_hint))
        val result = lastResult
        if (result != null) showFound(result, R.string.source_tracking) else showIdle()
    }

    private fun setTrackingChecked(checked: Boolean) {
        if (binding.switchTracking.isChecked == checked) return
        binding.switchTracking.setOnCheckedChangeListener(null)
        binding.switchTracking.isChecked = checked
        binding.switchTracking.setOnCheckedChangeListener(trackingSwitchListener)
        if (!checked) {
            locationManager.stopLocationUpdates()
            stopTrackingPulse()
            UiAnimations.changeText(binding.tvTrackingInfo, getString(R.string.live_tracking_hint))
        }
    }

    private fun showIdle() {
        setProgressVisible(false)
        stopStatusPulse()
        setButtonsEnabled(true)
        setStatus(
            R.drawable.ic_location,
            StatusTone.NEUTRAL,
            getString(R.string.status_ready_title),
            getString(R.string.status_ready_message),
        )
    }

    private fun showCached(result: VRLocation) {
        showResult(result, R.string.source_cache)
        setStatus(
            R.drawable.ic_history,
            StatusTone.CACHE,
            getString(R.string.status_cache_title),
            getString(R.string.status_cache_message, formatTime(result.location)),
        )
    }

    private fun showLoading(@StringRes source: Int) {
        waitingFor = null
        setProgressVisible(true)
        setButtonsEnabled(false)
        startStatusPulse()
        setStatus(
            R.drawable.ic_gps,
            StatusTone.LOADING,
            getString(R.string.status_loading_title),
            getString(R.string.status_loading_message, getString(source)),
        )
    }

    private fun showFound(result: VRLocation, @StringRes source: Int) {
        setProgressVisible(false)
        stopStatusPulse()
        setButtonsEnabled(true)
        showResult(result, source)
        updatePermissionChip()
        setStatus(
            R.drawable.ic_check_circle,
            StatusTone.SUCCESS,
            getString(R.string.status_found_title),
            getString(R.string.status_found_message, formatTime(result.location), getString(source)),
        )
    }

    private fun showResult(result: VRLocation, @StringRes source: Int) {
        lastResult = result
        val tracking = binding.switchTracking.isChecked
        if (tracking) {
            setProgressVisible(false)
            UiAnimations.changeText(
                binding.tvTrackingInfo,
                getString(R.string.tracking_distance, updateCount, DistanceUtils.formatDistance(travelledMeters)),
            )
        }

        UiAnimations.reveal(binding.cardCoordinates)
        UiAnimations.reveal(binding.cardAddress, delay = 90L)
        binding.rowLatitude.setValue(getString(R.string.value_coordinate, result.latitude))
        binding.rowLongitude.setValue(getString(R.string.value_coordinate, result.longitude))
        binding.rowAccuracy.setValue(getString(R.string.value_accuracy, result.accuracyMeters))
        binding.rowSpeed.setValue(result.speedKmph?.let { getString(R.string.value_speed, it) })
        binding.rowDirection.setValue(
            result.direction?.let { direction ->
                getString(R.string.value_direction, direction.shortName, result.bearingDegrees ?: 0f)
            }
        )
        binding.rowAltitude.setValue(result.altitudeMeters?.let { getString(R.string.value_altitude, it) })
        binding.rowPermission.setValue(
            getString(if (result.isPrecise) R.string.permission_precise else R.string.permission_approximate)
        )
        binding.rowSource.setValue(getString(source))
        binding.rowTime.setValue(formatTime(result.location))
        binding.rowDistance.root.isVisible = tracking || travelledMeters > 0
        binding.rowDistance.setValue(DistanceUtils.formatDistance(travelledMeters))
        showMockChip(result.isMock)

        val address = result.address
        UiAnimations.changeText(
            binding.tvFullAddress,
            address?.fullAddress?.ifBlank { null } ?: getString(R.string.address_unavailable),
        )
        binding.rowCity.setValue(address?.city)
        binding.rowState.setValue(address?.state)
        binding.rowCountry.setValue(address?.country)
        binding.rowPincode.setValue(address?.pincode)
        binding.btnCopy.isEnabled = !address?.fullAddress.isNullOrBlank()
    }

    private fun showError(error: LocationError, retry: (() -> Unit)?) {
        setProgressVisible(false)
        stopStatusPulse()
        setButtonsEnabled(true)
        updatePermissionChip()

        val (title, message) = when (error) {
            is LocationError.PermissionPermanentlyDenied ->
                R.string.error_permission_title to getString(R.string.error_permission_forever_message)
            is LocationError.PermissionDenied ->
                R.string.error_permission_title to getString(R.string.error_permission_message)
            is LocationError.PreciseLocationDenied ->
                R.string.error_precise_title to getString(R.string.error_precise_message)
            is LocationError.GpsNotEnabled ->
                R.string.error_gps_title to getString(R.string.error_gps_message)
            is LocationError.Timeout ->
                R.string.error_timeout_title to getString(R.string.error_timeout_message)
            is LocationError.MockLocationDetected ->
                R.string.error_mock_title to getString(R.string.error_mock_message)
            is LocationError.PlayServicesUnavailable ->
                R.string.error_play_services_title to getString(R.string.error_play_services_message)
            else -> R.string.error_generic_title to (error.message ?: getString(R.string.value_unknown))
        }
        setStatus(R.drawable.ic_error, StatusTone.ERROR, getString(title), message)
        UiAnimations.shake(binding.cardStatus)
        waitingFor = when (error) {
            is LocationError.PermissionDenied,
            is LocationError.PermissionPermanentlyDenied -> WaitingFor.PERMISSION
            is LocationError.PreciseLocationDenied -> WaitingFor.PRECISE
            is LocationError.GpsNotEnabled -> WaitingFor.GPS
            else -> null
        }

        if (error is LocationError.PermissionPermanentlyDenied) {
            showStatusAction(R.string.action_open_settings) { locationManager.openAppSettings() }
        } else if (retry != null) {
            showStatusAction(R.string.action_try_again, retry)
        }
    }

    private fun showStatusAction(@StringRes text: Int, action: () -> Unit) {
        binding.btnStatusAction.setText(text)
        binding.btnStatusAction.setTextColor(currentGradient[0])
        binding.btnStatusAction.setOnClickListener { action() }
        UiAnimations.reveal(binding.btnStatusAction, delay = 120L)
    }

    private fun setStatus(@DrawableRes icon: Int, tone: StatusTone, title: String, message: String) {
        binding.btnStatusAction.isVisible = false
        val target = intArrayOf(color(tone.start), color(tone.end))
        if (!target.contentEquals(currentGradient)) {
            gradientAnimator?.cancel()
            gradientAnimator = if (currentGradient.all { it == 0 }) {
                statusBackground.colors = target
                null
            } else {
                UiAnimations.animateGradient(statusBackground, currentGradient.copyOf(), target)
            }
            currentGradient = target
        }
        UiAnimations.changeText(binding.tvStatusTitle, title)
        UiAnimations.changeText(binding.tvStatusMessage, message)
        if (icon != currentStatusIcon) {
            currentStatusIcon = icon
            binding.ivStatus.setImageResource(icon)
            UiAnimations.pop(binding.ivStatus)
        }
    }

    private fun updateGpsChip(enabled: Boolean) {
        val chip = binding.chipGps
        chip.setText(if (enabled) R.string.chip_gps_on else R.string.chip_gps_off)
        chip.setChipIconResource(if (enabled) R.drawable.ic_gps else R.drawable.ic_gps_off)
        chip.chipBackgroundColor = ColorStateList.valueOf(
            color(if (enabled) R.color.white_20 else R.color.status_error_start)
        )
        val changed = gpsEnabled != null && gpsEnabled != enabled
        if (changed) UiAnimations.pop(chip)
        gpsEnabled = enabled
        if (changed && locationManager.isTrackingLocation) showTrackingPaused(!enabled)
        if (enabled && waitingFor == WaitingFor.GPS) resumeWaitingAction()
    }

    private fun updatePermissionChip() {
        val text = when (locationManager.permissionLevel()) {
            PermissionLevel.PRECISE -> R.string.permission_precise
            PermissionLevel.APPROXIMATE -> R.string.permission_approximate
            PermissionLevel.NONE -> R.string.permission_none
        }
        if (binding.chipPermission.text != getString(text)) {
            binding.chipPermission.setText(text)
            UiAnimations.pop(binding.chipPermission)
        }
    }

    private fun showMockChip(isMock: Boolean) {
        val chip = binding.chipMock
        val changed = chip.tag != isMock
        chip.tag = isMock
        val accent = if (isMock) Accent.RED else Accent.GREEN
        chip.setText(if (isMock) R.string.chip_fake_location else R.string.chip_real_location)
        chip.setChipIconResource(if (isMock) R.drawable.ic_error else R.drawable.ic_check_circle)
        chip.chipBackgroundColor = ColorStateList.valueOf(color(accent.container))
        chip.setTextColor(color(accent.color))
        chip.chipIconTint = ColorStateList.valueOf(color(accent.color))
        if (changed) UiAnimations.pop(chip)
    }

    private fun startStatusPulse() {
        if (statusPulse?.isRunning == true) return
        statusPulse = UiAnimations.pulse(binding.statusPulse)
    }

    private fun stopStatusPulse() {
        UiAnimations.stopPulse(statusPulse, binding.statusPulse)
        statusPulse = null
    }

    private fun startTrackingPulse() {
        if (trackingPulse?.isRunning == true) return
        trackingPulse = UiAnimations.pulse(binding.trackingPulse)
    }

    private fun stopTrackingPulse() {
        UiAnimations.stopPulse(trackingPulse, binding.trackingPulse)
        trackingPulse = null
    }

    private fun setProgressVisible(visible: Boolean) {
        if (visible) binding.progress.show() else binding.progress.hide()
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.btnGps.isEnabled = enabled
        binding.btnNetwork.isEnabled = enabled
        binding.btnCoroutine.isEnabled = enabled
    }

    private fun copyAddress() {
        val address = lastResult?.address?.fullAddress?.ifBlank { null } ?: return
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.section_address), address))
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    private fun openInMaps() {
        val result = lastResult ?: return
        val coordinates = String.format(Locale.US, "%.6f,%.6f", result.latitude, result.longitude)
        val intent = Intent(Intent.ACTION_VIEW, "geo:$coordinates?q=$coordinates".toUri())
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_maps_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun formatTime(location: Location): String =
        DateFormat.getTimeFormat(this).format(Date(location.time))

    @ColorInt
    private fun color(@ColorRes res: Int): Int = ContextCompat.getColor(this, res)

    private enum class WaitingFor { PERMISSION, PRECISE, GPS }

    private enum class StatusTone(@param:ColorRes val start: Int, @param:ColorRes val end: Int) {
        NEUTRAL(R.color.status_neutral_start, R.color.status_neutral_end),
        LOADING(R.color.status_loading_start, R.color.status_loading_end),
        SUCCESS(R.color.status_success_start, R.color.status_success_end),
        ERROR(R.color.status_error_start, R.color.status_error_end),
        CACHE(R.color.status_cache_start, R.color.status_cache_end),
    }
}

package io.github.vivekkumar9798.devicelocation.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import io.github.vivekkumar9798.devicelocation.callback.LocationUpdateListener
import io.github.vivekkumar9798.devicelocation.client.VRLocationClient
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.model.LocationError
import io.github.vivekkumar9798.devicelocation.model.TrackingMode
import io.github.vivekkumar9798.devicelocation.model.VRLocation

@Composable
fun rememberVRLocationClient(config: LocationConfig = LocationConfig()): VRLocationClient {
    val context = LocalContext.current
    val client = remember(context) { VRLocationClient(context, config) }
    client.config = config
    return client
}

@Composable
fun rememberLocationEnabledState(client: VRLocationClient = rememberVRLocationClient()): State<Boolean> =
    remember(client) { client.observeLocationEnabled() }.collectAsState(initial = client.isLocationEnabled())

data class LiveLocationState(
    val location: VRLocation? = null,
    val error: LocationError? = null,
    val mode: TrackingMode = TrackingMode.NORMAL,
)

@Composable
fun rememberLiveLocation(
    enabled: Boolean,
    client: VRLocationClient = rememberVRLocationClient(),
): State<LiveLocationState> {
    val state = remember(client) { mutableStateOf(LiveLocationState(location = client.getCachedLocation())) }
    DisposableEffect(client, enabled) {
        if (!enabled) return@DisposableEffect onDispose {}
        val request = client.requestLocationUpdates(
            listener = object : LocationUpdateListener {
                override fun onLocationUpdate(location: VRLocation) {
                    state.value = state.value.copy(location = location, error = null)
                }

                override fun onLocationUpdateError(error: LocationError) {
                    state.value = state.value.copy(error = error)
                }

                override fun onTrackingModeChanged(mode: TrackingMode) {
                    state.value = state.value.copy(mode = mode)
                }
            },
        )
        onDispose { request.cancel() }
    }
    return state
}

@Composable
fun CurrentLocationEffect(
    key: Any?,
    client: VRLocationClient = rememberVRLocationClient(),
    onResult: (Result<VRLocation>) -> Unit,
) {
    val callback = rememberUpdatedState(onResult)
    LaunchedEffect(client, key) {
        if (key != null) callback.value(client.currentLocation())
    }
}

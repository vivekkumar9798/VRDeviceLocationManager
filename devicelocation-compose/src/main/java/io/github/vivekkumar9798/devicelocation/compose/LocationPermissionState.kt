package io.github.vivekkumar9798.devicelocation.compose

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.vivekkumar9798.devicelocation.model.PermissionLevel
import io.github.vivekkumar9798.devicelocation.permission.VRLocationPermission

@Stable
class LocationPermissionState internal constructor(private val context: Context) {

    var level: PermissionLevel by mutableStateOf(VRLocationPermission.level(context))
        private set

    var isPermanentlyDenied: Boolean by mutableStateOf(false)
        private set

    var isDenied: Boolean by mutableStateOf(false)
        private set

    internal var launch: () -> Unit = {}

    val isGranted: Boolean get() = level != PermissionLevel.NONE

    val isPrecise: Boolean get() = level == PermissionLevel.PRECISE

    fun request() {
        if (isPermanentlyDenied) openAppSettings() else launch()
    }

    fun openAppSettings() = VRLocationPermission.openAppSettings(context)

    internal fun refresh() {
        level = VRLocationPermission.level(context)
        val activity = context.findActivity()
        isPermanentlyDenied = activity != null && VRLocationPermission.isPermanentlyDenied(activity)
        isDenied = !isGranted && VRLocationPermission.wasRequested(context)
    }
}

@Composable
fun rememberLocationPermissionState(onResult: (PermissionLevel) -> Unit = {}): LocationPermissionState {
    val context = LocalContext.current
    val state = remember(context) { LocationPermissionState(context).also { it.refresh() } }
    val callback by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        VRLocationPermission.markRequested(context)
        state.refresh()
        callback(state.level)
    }
    state.launch = { launcher.launch(VRLocationPermission.permissions) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, state) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) state.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return state
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

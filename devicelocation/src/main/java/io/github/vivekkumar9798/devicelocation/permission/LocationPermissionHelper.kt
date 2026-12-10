package io.github.vivekkumar9798.devicelocation.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.model.PermissionLevel
import io.github.vivekkumar9798.devicelocation.core.LocationHost
import io.github.vivekkumar9798.devicelocation.ui.LocationDialogs
import io.github.vivekkumar9798.devicelocation.utils.LocationConstants

internal class LocationPermissionHelper(
    private val host: LocationHost,
    private val key: String,
) {

    enum class Result { GRANTED, DENIED, PERMANENTLY_DENIED, APPROXIMATE_ONLY }

    private var launcher: ActivityResultLauncher<Array<String>>? = null
    private val waiters = mutableListOf<(Result) -> Unit>()

    fun hasPermission(): Boolean = hasPermission(host.activity)

    fun permissionLevel(): PermissionLevel = permissionLevel(host.activity)

    fun isPermanentlyDenied(): Boolean = VRLocationPermission.isPermanentlyDenied(host.activity)

    fun request(config: LocationConfig, onResult: (Result) -> Unit) {
        val level = permissionLevel()
        if (level == PermissionLevel.PRECISE || (level == PermissionLevel.APPROXIMATE && !config.requirePreciseLocation)) {
            onResult(Result.GRANTED)
            return
        }
        waiters += onResult
        if (waiters.size > 1) return

        if (level == PermissionLevel.NONE && config.showRationaleDialog && shouldShowRationale()) {
            LocationDialogs.showRationale(
                host.activity,
                config.rationaleText,
                onContinue = { launch(config) },
                onCancel = { finish(Result.DENIED) },
            )
        } else {
            launch(config)
        }
    }

    fun openAppSettings() = VRLocationPermission.openAppSettings(host.activity)

    fun release() {
        unregister()
        waiters.clear()
    }

    private fun launch(config: LocationConfig) {
        if (!host.isActive()) {
            release()
            return
        }
        unregister()
        val newLauncher = host.activity.activityResultRegistry.register(
            key,
            ActivityResultContracts.RequestMultiplePermissions()
        ) { _ ->
            unregister()
            VRLocationPermission.markRequested(host.activity)
            if (!host.isActive()) {
                waiters.clear()
                return@register
            }
            val level = permissionLevel()
            when {
                level == PermissionLevel.PRECISE -> finish(Result.GRANTED)
                level == PermissionLevel.APPROXIMATE ->
                    finish(if (config.requirePreciseLocation) Result.APPROXIMATE_ONLY else Result.GRANTED)
                isPermanentlyDenied() -> {
                    if (config.showSettingsDialog) {
                        LocationDialogs.showOpenSettings(host.activity, config.settingsText, ::openAppSettings)
                    }
                    finish(Result.PERMANENTLY_DENIED)
                }
                else -> finish(Result.DENIED)
            }
        }
        launcher = newLauncher
        newLauncher.launch(LocationConstants.PERMISSIONS)
    }

    private fun finish(result: Result) {
        val pending = waiters.toList()
        waiters.clear()
        pending.forEach { it(result) }
    }

    private fun unregister() {
        launcher?.unregister()
        launcher = null
    }

    private fun shouldShowRationale(): Boolean = VRLocationPermission.shouldShowRationale(host.activity)

    companion object {
        fun hasPermission(context: Context): Boolean = permissionLevel(context) != PermissionLevel.NONE

        fun permissionLevel(context: Context): PermissionLevel = when {
            isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) -> PermissionLevel.PRECISE
            isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION) -> PermissionLevel.APPROXIMATE
            else -> PermissionLevel.NONE
        }

        private fun isGranted(context: Context, permission: String): Boolean =
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}

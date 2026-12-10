package io.github.vivekkumar9798.devicelocation.permission

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.edit
import io.github.vivekkumar9798.devicelocation.model.PermissionLevel
import io.github.vivekkumar9798.devicelocation.utils.LocationConstants

object VRLocationPermission {

    private const val PREFS = "vr_device_location_permission"
    private const val KEY_REQUESTED = "requested"

    @JvmStatic
    val permissions: Array<String> get() = LocationConstants.PERMISSIONS.copyOf()

    @JvmStatic
    fun level(context: Context): PermissionLevel = LocationPermissionHelper.permissionLevel(context)

    @JvmStatic
    fun hasPermission(context: Context): Boolean = LocationPermissionHelper.hasPermission(context)

    @JvmStatic
    fun shouldShowRationale(activity: Activity): Boolean = LocationConstants.PERMISSIONS.any {
        ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
    }

    @JvmStatic
    fun wasRequested(context: Context): Boolean = prefs(context).getBoolean(KEY_REQUESTED, false)

    @JvmStatic
    fun markRequested(context: Context) {
        prefs(context).edit { putBoolean(KEY_REQUESTED, true) }
    }

    @JvmStatic
    fun isPermanentlyDenied(activity: Activity): Boolean =
        wasRequested(activity) && !hasPermission(activity) && !shouldShowRationale(activity)

    @JvmStatic
    fun openAppSettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

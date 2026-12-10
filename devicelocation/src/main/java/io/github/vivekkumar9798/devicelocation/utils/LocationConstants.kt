package io.github.vivekkumar9798.devicelocation.utils

import android.Manifest

internal object LocationConstants {

    const val KEY_PERMISSION = "vr_device_location_permission_"
    const val KEY_SETTINGS = "vr_device_location_settings_"

    val PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )
}

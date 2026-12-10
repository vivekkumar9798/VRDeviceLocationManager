package io.github.vivekkumar9798.devicelocation.security

import android.location.Location
import androidx.core.location.LocationCompat

object MockLocationDetector {

    @JvmStatic
    fun isMock(location: Location): Boolean = LocationCompat.isMock(location)
}

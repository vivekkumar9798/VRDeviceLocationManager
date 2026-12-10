package io.github.vivekkumar9798.devicelocation.model

import com.google.android.gms.location.Priority

enum class LocationAccuracy(internal val priority: Int) {
    HIGH(Priority.PRIORITY_HIGH_ACCURACY),
    BALANCED(Priority.PRIORITY_BALANCED_POWER_ACCURACY),
    LOW_POWER(Priority.PRIORITY_LOW_POWER),
    PASSIVE(Priority.PRIORITY_PASSIVE),
}

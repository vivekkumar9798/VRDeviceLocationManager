package io.github.vivekkumar9798.devicelocation.core

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import io.github.vivekkumar9798.devicelocation.utils.findComponentActivity

internal class LocationHost private constructor(
    private val activityProvider: () -> ComponentActivity?,
    val lifecycleOwner: LifecycleOwner,
) {

    val activity: ComponentActivity
        get() = activityProvider()
            ?: throw IllegalStateException("VRDeviceLocationManager is not attached to an activity")

    fun isActive(): Boolean {
        val current = activityProvider() ?: return false
        return !current.isFinishing && lifecycleOwner.lifecycle.currentState != Lifecycle.State.DESTROYED
    }

    companion object {
        fun from(context: Context): LocationHost {
            val activity = context.findComponentActivity()
                ?: throw IllegalArgumentException(
                    "VRDeviceLocationManager needs a ComponentActivity (e.g. AppCompatActivity) context"
                )
            return LocationHost({ activity }, activity)
        }

        fun from(fragment: Fragment): LocationHost =
            LocationHost({ fragment.activity }, fragment)
    }
}
